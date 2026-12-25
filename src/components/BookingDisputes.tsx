import { useState } from 'react';
import { AlertCircle, CheckCircle2, ShieldAlert } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { DisputeReason, DisputeRecord, Job, Locale } from '../types/database';
import { Button } from './ui';

type Props = {
  jobs: Job[];
  disputes: DisputeRecord[];
  locale: Locale;
  onSubmit: (input: {
    bookingId: string;
    jobTitle: string;
    reason: DisputeReason;
    description: string;
  }) => void;
};

export function BookingDisputes({ jobs, disputes, locale, onSubmit }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const [selectedJobId, setSelectedJobId] = useState(jobs[0]?.id ?? 'WN-48210');
  const [reason, setReason] = useState<DisputeReason>('quality');
  const [description, setDescription] = useState('');
  const [notice, setNotice] = useState('');

  const reasons: Array<[DisputeReason, string]> = [
    ['quality', t('reasonQuality')],
    ['payment', t('reasonPayment')],
    ['conduct', t('reasonConduct')],
    ['no_show', t('reasonNoShow')],
  ];

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const matched = jobs.find((j) => j.id === selectedJobId);
    onSubmit({
      bookingId: selectedJobId || 'WN-48210',
      jobTitle: matched?.title ?? 'Servicio WORKNOW',
      reason,
      description: description.trim() || '-',
    });
    setDescription('');
    setNotice(t('reportSuccess'));
  };

  return (
    <div className="grid gap-5 lg:grid-cols-[1.15fr_0.85fr]">
      <form
        onSubmit={handleSubmit}
        className="rounded-[20px] border border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface)] p-6 shadow-[var(--wn-shadow-sm)] space-y-5"
      >
        <div className="space-y-1">
          <div className="inline-flex items-center gap-2">
            <ShieldAlert className="w-5 h-5 text-[var(--wn-tertiary)]" />
            <h1 className="font-display text-[20px] font-bold text-[var(--wn-ink)]">
              {t('disputeFormTitle')}
            </h1>
          </div>
          <p className="text-sm text-[var(--wn-ink-variant)]">{t('disputeFormIntro')}</p>
        </div>

        <select
          value={selectedJobId}
          onChange={(e) => setSelectedJobId(e.target.value)}
          className="w-full min-h-[46px] rounded-[12px] border border-[var(--wn-outline-variant)]/70 bg-[var(--wn-surface)] px-3.5 text-sm text-[var(--wn-ink)]"
        >
          {jobs.map((j) => (
            <option key={j.id} value={j.id}>
              {j.id} — {j.title}
            </option>
          ))}
          <option value="WN-48210">WN-48210 — Trabajo en cocina</option>
        </select>

        <div className="space-y-2">
          <div className="text-sm font-semibold text-[var(--wn-ink)]">{t('reason')}</div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {reasons.map(([value, label]) => (
              <button
                key={value}
                type="button"
                onClick={() => setReason(value)}
                className={`min-h-[44px] rounded-[12px] border px-3.5 text-start text-sm font-medium transition cursor-pointer ${
                  reason === value
                    ? 'border-[var(--wn-primary)] bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)] font-semibold'
                    : 'border-[var(--wn-outline-variant)]/50 bg-[var(--wn-surface)] text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)]'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        <textarea
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          rows={4}
          placeholder={t('extraDetails')}
          className="w-full rounded-[12px] border border-[var(--wn-outline-variant)]/70 bg-[var(--wn-surface)] p-3.5 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
        />

        <Button type="submit" size="lg" className="w-full sm:w-auto">
          {t('sendReport')}
        </Button>

        {notice && (
          <div className="flex items-center gap-2 rounded-[12px] bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-3.5 py-2.5 text-sm font-medium">
            <CheckCircle2 className="w-4 h-4 shrink-0" />
            <span>{notice}</span>
          </div>
        )}
      </form>

      <div className="rounded-[20px] border border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface)] p-6 shadow-[var(--wn-shadow-sm)] space-y-4">
        <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
          {t('myReports')}
        </h2>
        <div className="divide-y divide-[var(--wn-outline-variant)]/30">
          {disputes.map((d) => (
            <div key={d.id} className="py-3.5 first:pt-0 last:pb-0 space-y-1.5">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <div className="text-sm font-semibold text-[var(--wn-ink)]">{d.jobTitle}</div>
                  <div className="font-mono-num text-[11px] text-[var(--wn-ink-variant)]">
                    #{d.id} • {d.createdAt}
                  </div>
                </div>
                <span className="inline-flex items-center gap-1 rounded-full bg-[var(--wn-surface-low)] px-2.5 py-0.5 text-[11px] font-semibold text-[var(--wn-ink)] shrink-0">
                  <AlertCircle className="w-3 h-3" />
                  {d.status}
                </span>
              </div>
              <p className="text-xs text-[var(--wn-ink-variant)]">{d.description}</p>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
