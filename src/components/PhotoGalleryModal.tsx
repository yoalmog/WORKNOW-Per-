import { useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, ImageOff, MapPin, X, ZoomIn, ZoomOut } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Locale } from '../types/database';

export type GalleryPhotoItem = {
  id: string;
  imageUrl: string;
  title: string;
  subtitle?: string;
};

type Props = {
  locale: Locale;
  items: GalleryPhotoItem[];
  initialIndex: number;
  providerName: string;
  onClose: () => void;
};

export function PhotoGalleryModal({
  locale,
  items,
  initialIndex,
  providerName,
  onClose,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [index, setIndex] = useState(
    Math.min(Math.max(0, initialIndex), Math.max(0, items.length - 1)),
  );
  const [zoomed, setZoomed] = useState(false);
  const [failedMap, setFailedMap] = useState<Record<string, boolean>>({});

  const total = items.length;
  const current = items[index] ?? null;

  const goPrev = () => {
    setZoomed(false);
    setIndex((i) => (i - 1 + total) % total);
  };

  const goNext = () => {
    setZoomed(false);
    setIndex((i) => (i + 1) % total);
  };

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        onClose();
      } else if (e.key === 'ArrowRight') {
        if (isRtl) goPrev();
        else goNext();
      } else if (e.key === 'ArrowLeft') {
        if (isRtl) goNext();
        else goPrev();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [total, isRtl]);

  if (!current) return null;

  const imgFailed = Boolean(failedMap[current.id]);

  return (
    <div
      dir={isRtl ? 'rtl' : 'ltr'}
      role="dialog"
      aria-modal="true"
      aria-label={current.title}
      onClick={onClose}
      className="fixed inset-0 z-50 bg-black/85 backdrop-blur-sm flex flex-col justify-between p-4 sm:p-6 wn-no-print"
    >
      {/* Top Bar */}
      <div
        onClick={(e) => e.stopPropagation()}
        className="flex items-center justify-between gap-3 text-white max-w-4xl w-full mx-auto"
      >
        <div className="min-w-0">
          <div className="text-xs font-semibold text-[#FFEDD5] truncate">{providerName}</div>
          <div className="font-display text-base sm:text-lg font-bold truncate">
            {current.title}
          </div>
          {current.subtitle && (
            <div className="inline-flex items-center gap-1 text-xs text-white/75">
              <MapPin className="w-3.5 h-3.5" />
              <span>{current.subtitle}</span>
            </div>
          )}
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <span className="font-mono-num rounded-full bg-white/15 px-3 py-1 text-xs font-semibold">
            {index + 1} / {total}
          </span>
          <button
            type="button"
            onClick={() => setZoomed((z) => !z)}
            aria-label={zoomed ? 'Zoom out' : 'Zoom in'}
            className="w-9 h-9 rounded-full bg-white/15 hover:bg-white/25 inline-flex items-center justify-center transition cursor-pointer"
          >
            {zoomed ? <ZoomOut className="w-4 h-4" /> : <ZoomIn className="w-4 h-4" />}
          </button>
          <button
            type="button"
            onClick={onClose}
            aria-label={t('close')}
            className="w-9 h-9 rounded-full bg-white/15 hover:bg-white/25 inline-flex items-center justify-center transition cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>
      </div>

      {/* Main Image Stage */}
      <div
        onClick={(e) => e.stopPropagation()}
        className="relative flex-1 flex items-center justify-center my-4 max-w-4xl w-full mx-auto overflow-hidden"
      >
        {total > 1 && (
          <button
            type="button"
            onClick={goPrev}
            aria-label="Previous photo"
            className="absolute start-2 sm:start-3 z-10 w-10 h-10 rounded-full bg-black/55 hover:bg-black/80 text-white border border-white/20 inline-flex items-center justify-center transition cursor-pointer"
          >
            <ChevronLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
          </button>
        )}

        <div
          key={current.id}
          className="wn-stage-enter w-full max-h-[68vh] flex items-center justify-center overflow-auto rounded-[18px]"
        >
          {imgFailed ? (
            <div className="w-full h-64 rounded-[18px] bg-white/10 border border-white/15 flex flex-col items-center justify-center gap-2 text-white/70">
              <ImageOff className="w-8 h-8" />
              <span className="text-xs">{current.title}</span>
            </div>
          ) : (
            <img
              src={current.imageUrl}
              alt={current.title}
              onClick={() => setZoomed((z) => !z)}
              onError={() => setFailedMap((prev) => ({ ...prev, [current.id]: true }))}
              className={`max-h-[68vh] w-auto rounded-[16px] object-contain shadow-2xl transition-transform duration-300 ease-out cursor-zoom-in ${
                zoomed ? 'scale-150 cursor-zoom-out' : 'scale-100'
              }`}
            />
          )}
        </div>

        {total > 1 && (
          <button
            type="button"
            onClick={goNext}
            aria-label="Next photo"
            className="absolute end-2 sm:end-3 z-10 w-10 h-10 rounded-full bg-black/55 hover:bg-black/80 text-white border border-white/20 inline-flex items-center justify-center transition cursor-pointer"
          >
            <ChevronRight className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
          </button>
        )}
      </div>

      {/* Thumbnail Strip */}
      {total > 1 && (
        <div
          onClick={(e) => e.stopPropagation()}
          className="flex items-center justify-center gap-2.5 overflow-x-auto pb-1 max-w-4xl w-full mx-auto"
        >
          {items.map((item, idx) => {
            const active = idx === index;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  setZoomed(false);
                  setIndex(idx);
                }}
                aria-label={item.title}
                className={`relative w-14 h-14 sm:w-16 sm:h-16 rounded-[12px] overflow-hidden shrink-0 border-2 transition cursor-pointer ${
                  active
                    ? 'border-[#FDBA74] scale-105 opacity-100'
                    : 'border-white/20 opacity-55 hover:opacity-90'
                }`}
              >
                <img
                  src={item.imageUrl}
                  alt=""
                  className="w-full h-full object-cover"
                />
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
