import { useEffect, useRef, useState } from 'react';
import L from 'leaflet';
import { Crosshair, MapPin } from 'lucide-react';
import { COPY, CUSCO_CENTER } from '../data/worknowData';
import type { GeoPoint, Locale } from '../types/database';
import { Button } from './ui';

type Props = {
  value: GeoPoint | null;
  center?: [number, number];
  onChange: (point: GeoPoint) => void;
  locale: Locale;
};

const pinIcon = L.divIcon({
  className: 'worknow-map-pin',
  html: `<div style="width:26px;height:26px;border-radius:9999px;background:#C2410C;border:3px solid #FFFFFF;box-shadow:0 4px 12px rgba(67,20,7,0.35);"></div>`,
  iconSize: [26, 26],
  iconAnchor: [13, 13],
});

export function LocationPicker({ value, center = CUSCO_CENTER, onChange, locale }: Props) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const markerRef = useRef<L.Marker | null>(null);
  const [locating, setLocating] = useState(false);
  const [gpsError, setGpsError] = useState('');
  const t = (key: string) => COPY[locale][key] ?? COPY.es[key] ?? key;

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;

    const initial: [number, number] = value ? [value.latitude, value.longitude] : center;
    const map = L.map(containerRef.current, {
      center: initial,
      zoom: value ? 15 : 13,
      scrollWheelZoom: false,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 19,
    }).addTo(map);

    if (value) {
      markerRef.current = L.marker([value.latitude, value.longitude], { icon: pinIcon }).addTo(map);
    }

    map.on('click', (event: L.LeafletMouseEvent) => {
      setGpsError('');
      onChange({ latitude: event.latlng.lat, longitude: event.latlng.lng });
    });

    mapRef.current = map;

    return () => {
      map.remove();
      mapRef.current = null;
      markerRef.current = null;
    };
  }, []);

  useEffect(() => {
    const map = mapRef.current;
    if (!map || !value) return;

    if (markerRef.current) {
      markerRef.current.setLatLng([value.latitude, value.longitude]);
    } else {
      markerRef.current = L.marker([value.latitude, value.longitude], { icon: pinIcon }).addTo(map);
    }
    map.setView([value.latitude, value.longitude], Math.max(map.getZoom(), 14), {
      animate: true,
    });
  }, [value?.latitude, value?.longitude]);

  const handleUseGps = () => {
    if (!navigator.geolocation) {
      setGpsError(t('gpsUnavailable'));
      return;
    }
    setLocating(true);
    setGpsError('');
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        onChange({ latitude: pos.coords.latitude, longitude: pos.coords.longitude });
        setLocating(false);
      },
      () => {
        setGpsError(t('gpsUnavailable'));
        setLocating(false);
      },
      { enableHighAccuracy: true, timeout: 8000 },
    );
  };

  return (
    <div className="space-y-2">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--wn-ink)]">
          <MapPin className="w-4 h-4 text-[var(--wn-primary)]" />
          <span>{t('pinOnMap')}</span>
        </div>
        <Button type="button" variant="secondary" size="sm" onClick={handleUseGps} disabled={locating}>
          <Crosshair className="w-3.5 h-3.5" />
          <span>{locating ? '…' : t('useGps')}</span>
        </Button>
      </div>

      <div className="overflow-hidden rounded-[14px] border border-[var(--wn-outline-variant)]/70 bg-[var(--wn-surface-low)] shadow-[var(--wn-shadow-sm)]">
        <div ref={containerRef} className="h-[190px] w-full" />
      </div>

      <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-[var(--wn-ink-variant)]">
        {value ? (
          <span className="font-mono-num">
            {value.latitude.toFixed(5)}, {value.longitude.toFixed(5)}
          </span>
        ) : (
          <span className="font-mono-num">
            {center[0].toFixed(4)}, {center[1].toFixed(4)}
          </span>
        )}
        {gpsError && <span className="text-[var(--wn-error)] font-medium">{gpsError}</span>}
      </div>
    </div>
  );
}
