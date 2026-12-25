import { AlertCircle, ShieldCheck } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Job, Locale } from '../types/database';
import { Button } from './ui';

type Props = {
  job: Job;
  locale: Locale;
  onClaimWarranty: (job: Job) => void;
};

export function WarrantyCard({ job, locale, onClaimWarranty }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const totalDays = job.warrantyDays ?? 14;
  const completedAt = job.completedAtIso ? new Date(job.completedAtIso).getTime() : Date.now();
  const elapsedDays = Math.max(0, Math.floor((Date.now() - completedAt) / (1000 * 60 * 60 * 24)));
  const remainingDays = Math.max(0, totalDays - elapsedDays);
  const pctRemaining = Math.max(0, Math.min(100, Math.round((remainingDays / totalDays) * 100)));
  const active = remainingDays > 0;

  return (
    <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-primary)]/25 p-4 sm:p-5 shadow-[var(--wn-shadow-sm)] space-y-3">
      <div className="flex items-start justify-between gap-3">
        <div className="flex items-center gap-2.5">
          <span
            className={`w-9 h-9 rounded-full inline-flex items-center justify-center shrink-0 ${
              active
                ? 'bg-[#DCFCE7] text-[#15803D]'
                : 'bg-[var(--wn-surface-mid)] text-[var(--wn-ink-variant)]'
            }`}
          >
            <ShieldCheck className="w-5 h-5" />
          </span>
          <div>
            <h3 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
              {t('warrantyTitle')}
            </h3>
            <div className="text-xs text-[var(--wn-ink-variant)]">
              {active
                ? `${remainingDays} / ${totalDays} ${t('warrantyDaysLeft')}`
                : t('warrantyExpired')}
            </div>
          </div>
        </div>
        <span
          className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold shrink-0 ${
            active
              ? 'bg-[#DCFCE7] text-[#15803D]'
              : 'bg-[var(--wn-surface-mid)] text-[var(--wn-ink-variant)]'
          }`}
        >
          {active ? t('warrantyActive') : t('warrantyExpired')}
        </span>
      </div>

      <div className="h-2 rounded-full bg-[var(--wn-surface-mid)] overflow-hidden">
        <div
          className={`h-full rounded-full transition-all duration-500 ${
            active ? 'bg-[var(--wn-success)]' : 'bg-[var(--wn-ink-subtle)]'
          }`}
          style={{ width: `${pctRemaining}%` }}
        />
      </div>

      <p className="text-xs text-[var(--wn-ink-variant)] leading-relaxed">{t('warrantyCoverage')}</p>

      {active && (
        <Button
          variant="secondary"
          size="sm"
          className="w-full sm:w-auto"
          onClick={() => onClaimWarranty(job)}
        >
          <AlertCircle className="w-4 h-4" />
          <span>{t('claimWarranty')}</span>
        </Button>
      )}
    </section>
  );
}
