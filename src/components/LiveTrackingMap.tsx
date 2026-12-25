import { useEffect, useMemo, useRef, useState } from 'react';
import L from 'leaflet';
import { Navigation, Pause, Play, RotateCcw } from 'lucide-react';
import { COPY, CUSCO_CENTER, haversineKm, LIMA_CENTER } from '../data/worknowData';
import type { Job, Locale } from '../types/database';

type Props = {
  job: Job;
  locale: Locale;
};

const destIcon = L.divIcon({
  className: 'worknow-dest-pin',
  html: `<div style="width:24px;height:24px;border-radius:9999px;background:#C2410C;border:3px solid #FFFFFF;box-shadow:0 4px 12px rgba(67,20,7,0.38);"></div>`,
  iconSize: [24, 24],
  iconAnchor: [12, 12],
});

const proIcon = L.divIcon({
  className: 'worknow-pro-pin',
  html: `<div style="width:30px;height:30px;border-radius:9999px;background:#F59E0B;border:3px solid #FFFFFF;box-shadow:0 4px 14px rgba(0,0,0,0.32);display:flex;align-items:center;justify-content:center;color:#1C1917;font-weight:800;font-size:12px;">PRO</div>`,
  iconSize: [30, 30],
  iconAnchor: [15, 15],
});

export function LiveTrackingMap({ job, locale }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const proMarkerRef = useRef<L.Marker | null>(null);
  const activeLineRef = useRef<L.Polyline | null>(null);

  const isLima = job.city.toLowerCase().includes('lima');
  const dest: [number, number] = useMemo(() => {
    if (job.location) return [job.location.latitude, job.location.longitude];
    return isLima ? LIMA_CENTER : CUSCO_CENTER;
  }, [job.location, isLima]);

  const start: [number, number] = useMemo(() => {
    if (job.activeProvider) {
      const p = isLima ? job.activeProvider.limaCoordinates : job.activeProvider.coordinates;
      // If provider coordinates happen to match destination closely, offset nicely
      if (Math.abs(p.latitude - dest[0]) > 0.002 || Math.abs(p.longitude - dest[1]) > 0.002) {
        return [p.latitude, p.longitude];
      }
    }
    return [dest[0] - 0.011, dest[1] - 0.013];
  }, [job.activeProvider, isLima, dest]);

  const initialProgress =
    job.status === 'arrived' ||
    job.status === 'in_progress' ||
    job.status === 'awaiting_customer_approval'
      ? 1
      : job.status === 'en_route'
        ? 0.42
        : 0.12;

  const [progress, setProgress] = useState(initialProgress);
  const [playing, setPlaying] = useState(job.status === 'en_route');

  useEffect(() => {
    setProgress(initialProgress);
    setPlaying(job.status === 'en_route');
  }, [job.id, job.status, initialProgress]);

  useEffect(() => {
    if (!playing || progress >= 1) return;
    const id = window.setInterval(() => {
      setProgress((prev) => {
        const next = Math.min(1, prev + 0.04);
        if (next >= 1) setPlaying(false);
        return next;
      });
    }, 900);
    return () => window.clearInterval(id);
  }, [playing, progress]);

  const currentPos: [number, number] = useMemo(
    () => [
      start[0] + (dest[0] - start[0]) * progress,
      start[1] + (dest[1] - start[1]) * progress,
    ],
    [start, dest, progress],
  );

  const kmLeft = useMemo(() => haversineKm(currentPos, dest), [currentPos, dest]);
  const minsLeft = Math.max(0, Math.round(kmLeft * 5.2));

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;

    const map = L.map(containerRef.current, {
      center: dest,
      zoom: 14,
      scrollWheelZoom: false,
      zoomControl: false,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 19,
    }).addTo(map);

    // Full route dashed line
    L.polyline([start, dest], {
      color: '#94A3B8',
      weight: 4,
      dashArray: '6 8',
      opacity: 0.75,
    }).addTo(map);

    // Traveled / remaining highlighted line
    activeLineRef.current = L.polyline([currentPos, dest], {
      color: '#C2410C',
      weight: 4.5,
      opacity: 0.95,
    }).addTo(map);

    L.marker(dest, { icon: destIcon }).addTo(map);
    proMarkerRef.current = L.marker(currentPos, { icon: proIcon }).addTo(map);

    const bounds = L.latLngBounds([start, dest]).pad(0.28);
    map.fitBounds(bounds);

    mapRef.current = map;

    return () => {
      map.remove();
      mapRef.current = null;
      proMarkerRef.current = null;
      activeLineRef.current = null;
    };
  }, [job.id]);

  useEffect(() => {
    if (proMarkerRef.current) {
      proMarkerRef.current.setLatLng(currentPos);
    }
    if (activeLineRef.current) {
      activeLineRef.current.setLatLngs([currentPos, dest]);
    }
  }, [currentPos, dest]);

  const canSimulate = job.status === 'confirmed' || job.status === 'en_route';

  return (
    <div className="rounded-[18px] overflow-hidden border border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface-low)] shadow-[var(--wn-shadow-sm)]">
      <div className="px-4 py-2.5 bg-[var(--wn-surface)] border-b border-[var(--wn-outline-variant)]/30 flex flex-wrap items-center justify-between gap-2">
        <div className="inline-flex items-center gap-2 text-xs font-bold text-[var(--wn-ink)]">
          <Navigation className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
          <span>{t('liveRouteTitle')}</span>
        </div>

        <div className="flex items-center gap-2">
          <span
            className={`rounded-full px-2.5 py-0.5 text-[11px] font-mono-num font-bold ${
              progress >= 1
                ? 'bg-[#DCFCE7] text-[#15803D]'
                : 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)]'
            }`}
          >
            {progress >= 1
              ? t('routeArrivedPill')
              : `${kmLeft.toFixed(1)} km • ${minsLeft} min`}
          </span>

          {canSimulate && (
            <div className="inline-flex items-center gap-1">
              <button
                type="button"
                onClick={() => {
                  if (progress >= 1) setProgress(0);
                  setPlaying((p) => !p);
                }}
                aria-label={playing ? t('routePause') : t('routePlay')}
                className="w-7 h-7 rounded-full bg-[var(--wn-surface-low)] hover:bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center cursor-pointer"
              >
                {playing ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
              </button>
              <button
                type="button"
                onClick={() => {
                  setPlaying(false);
                  setProgress(0.05);
                }}
                aria-label={t('routeReset')}
                className="w-7 h-7 rounded-full bg-[var(--wn-surface-low)] hover:bg-[var(--wn-secondary-container)] text-[var(--wn-ink-variant)] inline-flex items-center justify-center cursor-pointer"
              >
                <RotateCcw className="w-3.5 h-3.5" />
              </button>
            </div>
          )}
        </div>
      </div>

      <div ref={containerRef} className="h-[195px] w-full" />
    </div>
  );
}
