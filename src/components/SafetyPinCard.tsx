import { useState } from 'react';
import { Check, Copy, Navigation, ShieldCheck } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Job, Locale, Mode } from '../types/database';
import { Button } from './ui';

type Props = {
  job: Job;
  mode: Mode;
  locale: Locale;
  onVerifyPin: (pin: string) => boolean;
};

const ETA_STAGE_MAP: Record<string, { pct: number; minutes: string }> = {
  confirmed: { pct: 28, minutes: '18 min' },
  en_route: { pct: 64, minutes: '7 min' },
  arrived: { pct: 100, minutes: '0 min' },
  in_progress: { pct: 100, minutes: '0 min' },
  awaiting_customer_approval: { pct: 100, minutes: '0 min' },
};

export function SafetyPinCard({ job, mode, locale, onVerifyPin }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const [pinInput, setPinInput] = useState('');
  const [error, setError] = useState(false);
  const [copied, setCopied] = useState(false);

  const pin = job.safetyPin ?? '4821';
  const stage = ETA_STAGE_MAP[job.status] ?? { pct: 28, minutes: '18 min' };

  const copyPin = async () => {
    try {
      await navigator.clipboard.writeText(pin);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      // Clipboard may be unavailable inside restricted iframes
    }
  };

  const handleVerify = (e: React.FormEvent) => {
    e.preventDefault();
    const ok = onVerifyPin(pinInput.trim());
    setError(!ok);
    if (ok) setPinInput('');
  };

  const etaHeadline =
    job.status === 'in_progress' || job.status === 'awaiting_customer_approval'
      ? t('etaInProgress')
      : job.status === 'arrived'
        ? t('etaArrived')
        : `${t('etaLabel')}: ${job.activeProvider?.eta ?? stage.minutes}`;

  return (
    <section className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-primary)]/30 p-5 shadow-[var(--wn-shadow-sm)] space-y-4">
      {/* Live ETA Header */}
      <div className="space-y-2.5">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2 text-sm font-bold text-[var(--wn-ink)]">
            <span className="w-8 h-8 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center shrink-0">
              <Navigation className="w-4 h-4" />
            </span>
            <span>{etaHeadline}</span>
          </div>
          {job.pinVerified && (
            <span className="inline-flex items-center gap-1 rounded-full bg-[#DCFCE7] text-[#15803D] px-2.5 py-1 text-[11px] font-bold">
              <ShieldCheck className="w-3.5 h-3.5" />
              {t('pinVerifiedBadge')}
            </span>
          )}
        </div>

        <div className="h-2 rounded-full bg-[var(--wn-surface-mid)] overflow-hidden">
          <div
            className={`h-full rounded-full transition-all duration-700 ease-out ${
              stage.pct === 100 ? 'bg-[var(--wn-success)]' : 'bg-[var(--wn-primary)]'
            }`}
            style={{ width: `${stage.pct}%` }}
          />
        </div>
      </div>

      {/* 4-digit Arrival Safety PIN */}
      <div className="rounded-[16px] bg-[var(--wn-surface-low)] p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="space-y-1 min-w-0">
          <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wide text-[var(--wn-primary)]">
            <ShieldCheck className="w-4 h-4" />
            <span>{t('safetyPinTitle')}</span>
          </div>
          <p className="text-xs text-[var(--wn-ink-variant)]">
            {mode === 'provider' ? t('safetyPinProviderNote') : t('safetyPinCustomerNote')}
          </p>
        </div>

        {mode === 'provider' ? (
          job.pinVerified ? (
            <div className="font-mono-num text-xl font-bold text-[#15803D] tracking-[0.22em] px-3 py-1.5 rounded-[12px] bg-[#DCFCE7]/70 shrink-0">
              {pin}
            </div>
          ) : (
            <form onSubmit={handleVerify} className="flex flex-col items-stretch sm:items-end gap-1.5 shrink-0">
              <div className="flex items-center gap-2">
                <input
                  type="text"
                  inputMode="numeric"
                  maxLength={4}
                  value={pinInput}
                  onChange={(e) => {
                    setPinInput(e.target.value.replace(/\D/g, '').slice(0, 4));
                    setError(false);
                  }}
                  placeholder={t('pinPlaceholder')}
                  className="w-24 h-10 rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/60 text-center font-mono-num text-lg font-bold tracking-[0.2em] text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
                />
                <Button size="sm" type="submit" disabled={pinInput.length !== 4}>
                  {t('verifyPinBtn')}
                </Button>
              </div>
              {error && (
                <span className="text-[11px] font-semibold text-[var(--wn-error)]">
                  {t('pinMismatch')}
                </span>
              )}
            </form>
          )
        ) : (
          <div className="flex items-center gap-2 shrink-0">
            <div className="font-mono-num text-2xl font-extrabold text-[var(--wn-primary)] tracking-[0.25em] bg-[var(--wn-surface)] border border-[var(--wn-primary)]/30 rounded-[14px] px-4 py-2">
              {pin}
            </div>
            <button
              type="button"
              onClick={copyPin}
              aria-label={t('copyNumber')}
              className="w-10 h-10 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center hover:opacity-90 transition cursor-pointer"
            >
              {copied ? <Check className="w-4 h-4" /> : <Copy className="w-4 h-4" />}
            </button>
          </div>
        )}
      </div>
    </section>
  );
}
