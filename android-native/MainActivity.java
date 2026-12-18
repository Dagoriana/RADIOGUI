package ar.radioguillote.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import com.getcapacitor.BridgeActivity;
import java.lang.ref.WeakReference;

public class MainActivity extends BridgeActivity {
    private static WeakReference<MainActivity> instanceRef = new WeakReference<>(null);
    private boolean askedNotificationPermission = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instanceRef = new WeakReference<>(this);

        if (getBridge() != null && getBridge().getWebView() != null) {
            WebView webView = getBridge().getWebView();
            webView.getSettings().setMediaPlaybackRequiresUserGesture(false);
            webView.addJavascriptInterface(new RadioNativeBridge(this), "RadioNativeMedia");
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        instanceRef = new WeakReference<>(this);
    }

    @Override
    public void onDestroy() {
        MainActivity current = instanceRef.get();
        if (current == this) {
            instanceRef = new WeakReference<>(null);
        }
        super.onDestroy();
    }

    public static void dispatchMediaActionToWeb(String action) {
        final String safeAction;
        if ("play".equals(action)
                || "pause".equals(action)
                || "stop".equals(action)
                || "prev".equals(action)
                || "next".equals(action)) {
            safeAction = action;
        } else {
            return;
        }

        MainActivity activity = instanceRef.get();
        if (activity == null || activity.getBridge() == null) return;
        final WebView webView = activity.getBridge().getWebView();
        if (webView == null) return;

        webView.post(() -> webView.evaluateJavascript(
                "window.dispatchEvent(new CustomEvent('radiogui-media-action',{detail:{action:'"
                        + safeAction
                        + "'}}));",
                null));
    }

    private void ensureNotificationPermission() {
        if (askedNotificationPermission) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                askedNotificationPermission = true;
                runOnUiThread(() -> requestPermissions(
                        new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1001));
            }
        }
    }

    private static class RadioNativeBridge {
        private final WeakReference<MainActivity> activityRef;

        RadioNativeBridge(MainActivity activity) {
            this.activityRef = new WeakReference<>(activity);
        }

        @JavascriptInterface
        public void updatePlayback(String title, String subtitle, boolean isPlaying) {
            MainActivity activity = activityRef.get();
            if (activity == null || activity.isFinishing()) return;

            activity.ensureNotificationPermission();

            Intent intent = new Intent(activity, RadioMediaService.class);
            intent.setAction(RadioMediaService.ACTION_UPDATE);
            intent.putExtra(RadioMediaService.EXTRA_TITLE, title != null ? title : "RADIOGUI LLOTE");
            intent.putExtra(RadioMediaService.EXTRA_SUBTITLE, subtitle != null ? subtitle : "En Vivo");
            intent.putExtra(RadioMediaService.EXTRA_IS_PLAYING, isPlaying);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                activity.startForegroundService(intent);
            } else {
                activity.startService(intent);
            }
        }

        @JavascriptInterface
        public void stopPlayback() {
            MainActivity activity = activityRef.get();
            if (activity == null) return;
            activity.stopService(new Intent(activity, RadioMediaService.class));
        }
    }
}
