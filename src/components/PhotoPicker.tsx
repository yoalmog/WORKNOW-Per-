import { useRef } from 'react';
import { Camera, X } from 'lucide-react';
import { readFilesAsDataUrls } from '../lib/storage';
import { COPY } from '../data/worknowData';
import type { Locale } from '../types/database';

type Props = {
  locale: Locale;
  photos: string[];
  onChange: (next: string[]) => void;
  label?: string;
  helper?: string;
  maxCount?: number;
  compact?: boolean;
};

export function PhotoPicker({
  locale,
  photos,
  onChange,
  label,
  helper,
  maxCount = 4,
  compact = false,
}: Props) {
  const inputRef = useRef<HTMLInputElement | null>(null);
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;

  const handleFiles = async (files: FileList | null) => {
    const remaining = Math.max(0, maxCount - photos.length);
    if (remaining === 0) return;
    const urls = await readFilesAsDataUrls(files, remaining);
    if (urls.length > 0) {
      onChange([...photos, ...urls]);
    }
    if (inputRef.current) inputRef.current.value = '';
  };

  const removeAt = (idx: number) => {
    onChange(photos.filter((_, i) => i !== idx));
  };

  return (
    <div className="space-y-2">
      {label && (
        <div className="text-[15px] font-semibold text-[var(--wn-ink)]">{label}</div>
      )}

      <input
        ref={inputRef}
        type="file"
        accept="image/*"
        multiple
        onChange={(e) => void handleFiles(e.target.files)}
        className="hidden"
      />

      {photos.length > 0 && (
        <div className="flex flex-wrap gap-2.5">
          {photos.map((url, idx) => (
            <div
              key={`${idx}-${url.slice(0, 24)}`}
              className="relative w-20 h-20 rounded-[12px] overflow-hidden border border-[var(--wn-outline-variant)]/60 bg-[var(--wn-surface-mid)] shadow-[var(--wn-shadow-sm)]"
            >
              <img src={url} alt="" className="w-full h-full object-cover" />
              <button
                type="button"
                aria-label={t('removePhoto')}
                onClick={() => removeAt(idx)}
                className="absolute top-1 end-1 w-6 h-6 rounded-full bg-[#181C1C]/80 text-white flex items-center justify-center hover:bg-[#BA1A1A] transition cursor-pointer"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          ))}

          {photos.length < maxCount && (
            <button
              type="button"
              onClick={() => inputRef.current?.click()}
              className="w-20 h-20 rounded-[12px] border border-dashed border-[var(--wn-outline)] bg-[var(--wn-surface-low)] flex flex-col items-center justify-center gap-1 text-[var(--wn-primary)] hover:bg-[var(--wn-surface-mid)] transition cursor-pointer"
            >
              <Camera className="w-5 h-5" />
              <span className="text-[11px] font-semibold">{t('add')}</span>
            </button>
          )}
        </div>
      )}

      {photos.length === 0 && (
        compact ? (
          <button
            type="button"
            onClick={() => inputRef.current?.click()}
            className="w-24 h-24 rounded-[12px] border border-dashed border-[var(--wn-outline)] bg-[var(--wn-surface-low)] flex flex-col items-center justify-center gap-1.5 text-[var(--wn-primary)] hover:bg-[var(--wn-surface-mid)] transition cursor-pointer"
          >
            <Camera className="w-6 h-6" />
            <span className="text-[11px] font-semibold">{t('add')}</span>
          </button>
        ) : (
          <button
            type="button"
            onClick={() => inputRef.current?.click()}
            className="w-full rounded-[16px] bg-[var(--wn-surface-low)] border border-dashed border-[var(--wn-outline)] py-7 px-4 flex flex-col items-center justify-center gap-1.5 text-[var(--wn-ink-variant)] hover:bg-[var(--wn-surface-mid)] transition cursor-pointer"
          >
            <Camera className="w-7 h-7 text-[var(--wn-primary)]" />
            <span className="text-xs font-semibold text-[var(--wn-ink)]">{t('addPhotos')}</span>
            <span className="text-xs">{helper ?? t('addPhotosSub')}</span>
          </button>
        )
      )}
    </div>
  );
}
