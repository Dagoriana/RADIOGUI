package ar.radioguillote.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

public class RadioMediaService extends Service {
    public static final String ACTION_UPDATE = "ar.radioguillote.app.ACTION_UPDATE";
    public static final String ACTION_PLAY = "ar.radioguillote.app.ACTION_PLAY";
    public static final String ACTION_PAUSE = "ar.radioguillote.app.ACTION_PAUSE";
    public static final String ACTION_PREV = "ar.radioguillote.app.ACTION_PREV";
    public static final String ACTION_NEXT = "ar.radioguillote.app.ACTION_NEXT";
    public static final String ACTION_STOP = "ar.radioguillote.app.ACTION_STOP";

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_SUBTITLE = "subtitle";
    public static final String EXTRA_IS_PLAYING = "isPlaying";

    private static final String CHANNEL_ID = "radiogui_playback_channel";
    private static final int NOTIFICATION_ID = 7071;

    private MediaSession mediaSession;
    private PowerManager.WakeLock wakeLock;
    private Bitmap appIconBitmap;

    private String currentTitle = "RADIOGUI LLOTE";
    private String currentSubtitle = "Argentina en vivo";
    private boolean currentIsPlaying = false;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();

        int iconRes = getApplicationInfo().icon;
        if (iconRes != 0) {
            appIconBitmap = BitmapFactory.decodeResource(getResources(), iconRes);
        }

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RadioGuiLlote::MediaWakeLock");
            wakeLock.setReferenceCounted(false);
        }

        mediaSession = new MediaSession(this, "RadioGuiLloteSession");
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                MainActivity.dispatchMediaActionToWeb("play");
            }

            @Override
            public void onPause() {
                MainActivity.dispatchMediaActionToWeb("pause");
            }

            @Override
            public void onStop() {
                MainActivity.dispatchMediaActionToWeb("stop");
                stopServiceCleanly();
            }

            @Override
            public void onSkipToNext() {
                MainActivity.dispatchMediaActionToWeb("next");
            }

            @Override
            public void onSkipToPrevious() {
                MainActivity.dispatchMediaActionToWeb("prev");
            }
        });
        mediaSession.setActive(true);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            showForegroundNotification();
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        if (ACTION_PLAY.equals(action)) {
            MainActivity.dispatchMediaActionToWeb("play");
            return START_STICKY;
        } else if (ACTION_PAUSE.equals(action)) {
            MainActivity.dispatchMediaActionToWeb("pause");
            return START_STICKY;
        } else if (ACTION_PREV.equals(action)) {
            MainActivity.dispatchMediaActionToWeb("prev");
            return START_STICKY;
        } else if (ACTION_NEXT.equals(action)) {
            MainActivity.dispatchMediaActionToWeb("next");
            return START_STICKY;
        } else if (ACTION_STOP.equals(action)) {
            MainActivity.dispatchMediaActionToWeb("stop");
            stopServiceCleanly();
            return START_NOT_STICKY;
        }

        if (intent.hasExtra(EXTRA_TITLE)) {
            currentTitle = intent.getStringExtra(EXTRA_TITLE);
        }
        if (intent.hasExtra(EXTRA_SUBTITLE)) {
            currentSubtitle = intent.getStringExtra(EXTRA_SUBTITLE);
        }
        if (intent.hasExtra(EXTRA_IS_PLAYING)) {
            currentIsPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, false);
        }

        updateWakeLock();
        updateMediaSessionState();
        showForegroundNotification();

        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        if (!currentIsPlaying) {
            stopServiceCleanly();
        }
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        releaseWakeLock();
        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
            mediaSession = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void stopServiceCleanly() {
        releaseWakeLock();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        stopSelf();
    }

    private void updateWakeLock() {
        if (wakeLock == null) return;
        if (currentIsPlaying && !wakeLock.isHeld()) {
            wakeLock.acquire(12 * 60 * 60 * 1000L);
        } else if (!currentIsPlaying && wakeLock.isHeld()) {
            wakeLock.release();
        }
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
    }

    private void updateMediaSessionState() {
        if (mediaSession == null) return;

        long actions = PlaybackState.ACTION_PLAY
                | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_STOP
                | PlaybackState.ACTION_SKIP_TO_NEXT
                | PlaybackState.ACTION_SKIP_TO_PREVIOUS;

        PlaybackState state = new PlaybackState.Builder()
                .setActions(actions)
                .setState(
                        currentIsPlaying ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                        PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                        currentIsPlaying ? 1.0f : 0.0f)
                .build();
        mediaSession.setPlaybackState(state);

        MediaMetadata.Builder metadataBuilder = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, currentTitle)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, currentSubtitle)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "RADIOGUI LLOTE · En Vivo");

        if (appIconBitmap != null) {
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, appIconBitmap);
        }
        mediaSession.setMetadata(metadataBuilder.build());
    }

    private void showForegroundNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        PendingIntent prevIntent = serviceActionIntent(ACTION_PREV, 1);
        PendingIntent playPauseIntent = serviceActionIntent(
                currentIsPlaying ? ACTION_PAUSE : ACTION_PLAY, 2);
        PendingIntent nextIntent = serviceActionIntent(ACTION_NEXT, 3);
        PendingIntent stopIntent = serviceActionIntent(ACTION_STOP, 4);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        builder.setContentTitle(currentTitle)
                .setContentText(currentSubtitle)
                .setSubText("RADIOGUI LLOTE")
                .setSmallIcon(currentIsPlaying
                        ? android.R.drawable.ic_media_play
                        : android.R.drawable.ic_media_pause)
                .setContentIntent(contentIntent)
                .setDeleteIntent(stopIntent)
                .setOngoing(currentIsPlaying)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_TRANSPORT)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_previous, "Anterior", prevIntent).build())
                .addAction(new Notification.Action.Builder(
                        currentIsPlaying
                                ? android.R.drawable.ic_media_pause
                                : android.R.drawable.ic_media_play,
                        currentIsPlaying ? "Pausar" : "Escuchar",
                        playPauseIntent).build())
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_next, "Siguiente", nextIntent).build())
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_menu_close_clear_cancel, "Detener", stopIntent).build());

        if (appIconBitmap != null) {
            builder.setLargeIcon(appIconBitmap);
        }

        if (mediaSession != null) {
            builder.setStyle(new Notification.MediaStyle()
                    .setMediaSession(mediaSession.getSessionToken())
                    .setShowActionsInCompactView(0, 1, 2));
        }

        Notification notification = builder.build();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private PendingIntent serviceActionIntent(String action, int requestCode) {
        Intent intent = new Intent(this, RadioMediaService.class);
        intent.setAction(action);
        return PendingIntent.getService(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Reproducción de Radio",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Controles en barra de notificaciones y pantalla de bloqueo");
            channel.setShowBadge(false);
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }
}
