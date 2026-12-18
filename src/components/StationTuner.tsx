import React from 'react';
import {Search, Star, Volume2, X} from 'lucide-react';
import {PlaybackStatus, RadioStation, StationCategory} from '../types/radio';

interface StationTunerProps {
  stations: RadioStation[];
  favoriteIds: Set<string>;
  currentStationId: string | null;
  status: PlaybackStatus;
  searchQuery: string;
  activeCategory: StationCategory;
  dataSaverActive: boolean;
  onSearchChange: (q: string) => void;
  onCategoryChange: (cat: StationCategory) => void;
  onSelectStation: (station: RadioStation) => void;
  onToggleFavorite: (id: string) => void;
}

const CATEGORIES: Array<{id: StationCategory; label: string}> = [
  {id: 'todas', label: 'Todas'},
  {id: 'favoritas', label: 'Favoritas'},
  {id: 'bajo-consumo', label: '≤ 64k'},
  {id: 'noticias', label: 'Noticias'},
  {id: 'rock', label: 'Rock'},
  {id: 'musica', label: 'Música'},
  {id: 'provincias', label: 'Provincias'},
];

export const StationTuner: React.FC<StationTunerProps> = ({
  stations,
  favoriteIds,
  currentStationId,
  status,
  searchQuery,
  activeCategory,
  dataSaverActive,
  onSearchChange,
  onCategoryChange,
  onSelectStation,
  onToggleFavorite,
}) => {
  return (
    <section
      aria-label="Lista de emisoras"
      className="winamp-chassis rounded-2xl border border-zinc-300 bg-zinc-200/80 p-3.5 sm:p-4 dark:border-zinc-800 dark:bg-[#171a21] min-w-0"
    >
      <div className="flex items-center justify-between gap-2 pb-2.5 border-b border-zinc-300/80 dark:border-zinc-800">
        <div className="min-w-0">
          <h2 className="font-display text-sm sm:text-base font-semibold text-zinc-900 dark:text-zinc-100 truncate">
            Emisoras Argentinas
          </h2>
          <p className="text-xs text-zinc-500 dark:text-zinc-400 truncate">
            {stations.length} radios{dataSaverActive ? ' · Ahorro ≤ 64k' : ''}
          </p>
        </div>
      </div>

      {/* Search + Wrapped Category Filter (Zero horizontal scroll!) */}
      <div className="mt-3 space-y-2.5">
        <div className="relative">
          <Search
            className="w-4 h-4 text-zinc-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none"
            aria-hidden="true"
          />
          <input
            type="search"
            value={searchQuery}
            onChange={(e) => onSearchChange(e.target.value)}
            placeholder="Buscar radio, ciudad o frecuencia..."
            aria-label="Buscar emisora"
            className="w-full rounded-xl border border-zinc-300 bg-white pl-9 pr-9 py-2 text-sm text-zinc-900 placeholder:text-zinc-400 focus:outline-none focus:ring-2 focus:ring-sky-500 dark:border-zinc-700 dark:bg-zinc-900 dark:text-zinc-100"
          />
          {searchQuery && (
            <button
              type="button"
              onClick={() => onSearchChange('')}
              aria-label="Limpiar búsqueda"
              className="absolute right-2 top-1/2 -translate-y-1/2 p-1.5 text-zinc-400 hover:text-zinc-700 dark:hover:text-zinc-200"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        <div
          role="tablist"
          aria-label="Filtrar por categoría"
          className="flex flex-wrap items-center gap-1.5"
        >
          {CATEGORIES.map((cat) => {
            const active = activeCategory === cat.id;
            return (
              <button
                key={cat.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => onCategoryChange(cat.id)}
                className={`px-2.5 py-1.5 text-xs font-medium rounded-lg transition-colors min-h-[36px] ${
                  active
                    ? 'bg-sky-500 text-slate-950 font-semibold'
                    : 'bg-white/75 text-zinc-700 hover:bg-white dark:bg-zinc-800/80 dark:text-zinc-300 dark:hover:bg-zinc-800'
                }`}
              >
                {cat.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Playlist Rows */}
      <div className="mt-3 rounded-xl border border-zinc-300 bg-white dark:border-zinc-800 dark:bg-[#0e1116] overflow-hidden">
        {stations.length === 0 ? (
          <div className="px-4 py-8 text-center text-xs text-zinc-500 dark:text-zinc-400">
            Sin resultados para ese filtro.
          </div>
        ) : (
          <ul className="divide-y divide-zinc-200/80 dark:divide-zinc-800/80 lg:max-h-[540px] lg:overflow-y-auto">
            {stations.map((station, idx) => {
              const isSelected = currentStationId === station.id;
              const isLive = isSelected && status === 'playing';
              const isFav = favoriteIds.has(station.id);

              return (
                <li
                  key={station.id}
                  className={`flex items-center justify-between gap-1.5 px-2.5 py-1 transition-colors min-w-0 ${
                    isSelected
                      ? 'bg-sky-500/12 dark:bg-sky-500/15'
                      : 'hover:bg-zinc-100/80 dark:hover:bg-zinc-800/40'
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => onSelectStation(station)}
                    className="flex items-center gap-2.5 min-w-0 flex-1 text-left py-2 min-h-[48px]"
                  >
                    <span
                      className={`font-lcd text-xs w-5 text-right shrink-0 ${
                        isSelected
                          ? 'text-sky-600 dark:text-sky-400 font-semibold'
                          : 'text-zinc-400 dark:text-zinc-500'
                      }`}
                    >
                      {isLive ? (
                        <Volume2 className="w-3.5 h-3.5 inline text-emerald-500" aria-label="En vivo" />
                      ) : (
                        String(idx + 1).padStart(2, '0')
                      )}
                    </span>

                    <div className="min-w-0 flex-1">
                      <div
                        className={`text-sm font-medium truncate ${
                          isSelected
                            ? 'text-sky-700 dark:text-sky-300 font-semibold'
                            : 'text-zinc-900 dark:text-zinc-100'
                        }`}
                      >
                        {station.name}
                      </div>
                      <div className="text-xs text-zinc-500 dark:text-zinc-400 truncate">
                        {station.frequency} · {station.city}
                      </div>
                    </div>

                    <span className="font-lcd text-[11px] text-zinc-500 dark:text-zinc-400 shrink-0 pr-1">
                      {station.bitrate}k
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={() => onToggleFavorite(station.id)}
                    aria-label={isFav ? `Quitar ${station.name}` : `Guardar ${station.name}`}
                    className={`flex items-center justify-center min-h-[44px] min-w-[44px] rounded-lg shrink-0 ${
                      isFav
                        ? 'text-amber-500'
                        : 'text-zinc-400 hover:text-zinc-700 dark:hover:text-zinc-200'
                    }`}
                  >
                    <Star className={`w-4 h-4 ${isFav ? 'fill-current' : ''}`} />
                  </button>
                </li>
              );
            })}
          </ul>
        )}
      </div>
    </section>
  );
};
