import { useState } from 'react';
import { Columns2 } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Locale } from '../types/database';

type Props = {
  locale: Locale;
  beforeUrl: string;
  afterUrl: string;
};

export function BeforeAfterSlider({ locale, beforeUrl, afterUrl }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const [pos, setPos] = useState(50);

  return (
    <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 sm:p-5 shadow-[var(--wn-shadow-sm)] space-y-3">
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Columns2 className="w-4 h-4 text-[var(--wn-primary)]" />
          <h3 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
            {t('beforeAfterTitle')}
          </h3>
        </div>
        <span className="text-[11px] font-mono-num text-[var(--wn-ink-variant)]">{pos}%</span>
      </div>

      <div className="relative w-full aspect-[16/10] rounded-[14px] overflow-hidden bg-[var(--wn-surface-mid)] select-none border border-[var(--wn-outline-variant)]/35">
        {/* After image (full background) */}
        <img
          src={afterUrl}
          alt={t('afterLabel')}
          draggable={false}
          className="absolute inset-0 w-full h-full object-cover"
        />

        {/* Before image (clipped left side) */}
        <div
          className="absolute inset-y-0 left-0 overflow-hidden"
          style={{ width: `${pos}%` }}
        >
          <img
            src={beforeUrl}
            alt={t('beforeLabel')}
            draggable={false}
            className="absolute inset-y-0 left-0 h-full object-cover max-w-none"
            style={{ width: pos > 0 ? `${(100 / pos) * 100}%` : '100%' }}
          />
        </div>

        {/* Labels */}
        <span className="absolute top-2.5 left-2.5 rounded-full bg-black/65 text-white px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wide">
          {t('beforeLabel')}
        </span>
        <span className="absolute top-2.5 right-2.5 rounded-full bg-[var(--wn-primary)]/90 text-white px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wide">
          {t('afterLabel')}
        </span>

        {/* Vertical divider handle */}
        <div
          className="pointer-events-none absolute inset-y-0 w-0.5 bg-white shadow-[0_0_8px_rgba(0,0,0,0.5)]"
          style={{ left: `${pos}%` }}
        >
          <div className="absolute top-1/2 -translate-x-1/2 -translate-y-1/2 w-9 h-9 rounded-full bg-white text-[var(--wn-primary)] shadow-md flex items-center justify-center border border-[var(--wn-primary)]/30">
            <Columns2 className="w-4 h-4" />
          </div>
        </div>

        {/* Accessible range control overlay */}
        <input
          type="range"
          min={5}
          max={95}
          value={pos}
          onChange={(e) => setPos(Number(e.target.value))}
          aria-label={t('beforeAfterTitle')}
          className="absolute inset-0 w-full h-full opacity-0 cursor-ew-resize"
        />
      </div>

      <p className="text-xs text-[var(--wn-ink-variant)]">{t('beforeAfterHint')}</p>
    </section>
  );
}
