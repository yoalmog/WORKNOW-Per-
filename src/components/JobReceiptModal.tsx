import { useState } from 'react';
import { Check, CheckCircle2, Copy, Printer, RotateCcw, X } from 'lucide-react';
import { COPY, money } from '../data/worknowData';
import type { Job, Locale } from '../types/database';
import { Button, WorknowLogo } from './ui';

type Props = {
  locale: Locale;
  job: Job;
  customerName: string;
  onClose: () => void;
  onBookAgain?: (job: Job) => void;
};

export function JobReceiptModal({ locale, job, customerName, onClose, onBookAgain }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [copied, setCopied] = useState(false);

  const fee = Number((job.price * 0.1).toFixed(2));
  const net = Number((job.price - fee).toFixed(2));
  const receiptId = `REC-${job.id}`;
  const methodLabel =
    job.paymentMethod === 'yape'
      ? 'Yape'
      : job.paymentMethod === 'plin'
        ? 'Plin'
        : job.paymentMethod === 'digital'
          ? t('digital')
          : t('cash');

  const summaryText = [
    `WORKNOW Perú — ${t('receiptTitle')}`,
    `${receiptId} • ${job.createdAt}`,
    `${job.title}`,
    `${t('customer')}: ${customerName}`,
    `${t('provider')}: ${job.activeProvider?.name ?? '—'}`,
    `${t('zone')}: ${job.district}, ${job.city}`,
    `${methodLabel}${job.paymentRef ? ` (${job.paymentRef})` : ''}`,
    `${t('totalAmount')}: S/ ${job.price.toFixed(2)}`,
  ].join('\n');

  const handleCopy = () => {
    navigator.clipboard?.writeText(summaryText).catch(() => undefined);
    setCopied(true);
    window.setTimeout(() => setCopied(false), 2000);
  };

  return (
    <div
      dir={isRtl ? 'rtl' : 'ltr'}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-[2px] p-4"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="wn-print-area wn-stage-enter w-full max-w-md rounded-[24px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-lg)] overflow-hidden"
      >
        {/* Header */}
        <div className="px-6 py-5 bg-[var(--wn-surface-low)] border-b border-dashed border-[var(--wn-outline-variant)] flex items-center justify-between gap-3">
          <WorknowLogo compact />
          <div className="flex items-center gap-2">
            <span className="inline-flex items-center gap-1 rounded-full bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-2.5 py-0.5 text-[11px] font-semibold">
              <CheckCircle2 className="w-3.5 h-3.5" />
              <span>{job.paymentRecorded ? t('paymentRecorded') : t('statusCompleted')}</span>
            </span>
            <button
              type="button"
              onClick={onClose}
              aria-label={t('close')}
              className="wn-no-print w-8 h-8 rounded-full hover:bg-[var(--wn-surface-mid)] inline-flex items-center justify-center text-[var(--wn-ink-variant)] cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Receipt Body */}
        <div className="p-6 space-y-5">
          <div className="text-center space-y-1">
            <div className="text-xs font-semibold uppercase tracking-wider text-[var(--wn-ink-variant)]">
              {t('receiptTitle')}
            </div>
            <div className="font-display text-[32px] font-bold text-[var(--wn-primary)] tabular-nums">
              {money(job.price)}
            </div>
            <div className="font-mono-num text-xs text-[var(--wn-ink-subtle)]">
              {receiptId} • {job.createdAt}
            </div>
          </div>

          <div className="rounded-[16px] bg-[var(--wn-surface-low)] p-4 space-y-2.5 text-sm">
            <div className="flex justify-between gap-3">
              <span className="text-[var(--wn-ink-variant)]">{t('myJobs')}</span>
              <span className="font-semibold text-[var(--wn-ink)] text-end truncate max-w-[60%]">
                {job.title}
              </span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-[var(--wn-ink-variant)]">{t('customer')}</span>
              <span className="font-medium text-[var(--wn-ink)]">{customerName}</span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-[var(--wn-ink-variant)]">{t('provider')}</span>
              <span className="font-medium text-[var(--wn-ink)]">
                {job.activeProvider?.name ?? '—'}
              </span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-[var(--wn-ink-variant)]">{t('zone')}</span>
              <span className="font-medium text-[var(--wn-ink)] text-end">
                {job.district}, {job.city.split(',')[0]}
              </span>
            </div>
            <div className="flex justify-between gap-3">
              <span className="text-[var(--wn-ink-variant)]">{t('action')}</span>
              <span className="font-semibold text-[var(--wn-ink)]">
                {methodLabel}
                {job.paymentRef ? ` • ${job.paymentRef}` : ''}
              </span>
            </div>
          </div>

          {/* Itemized totals */}
          <div className="border-t border-dashed border-[var(--wn-outline-variant)] pt-4 space-y-1.5 text-xs">
            <div className="flex justify-between text-[var(--wn-ink-variant)]">
              <span>{t('subtotal')}</span>
              <span className="font-mono-num">S/ {net.toFixed(2)}</span>
            </div>
            <div className="flex justify-between text-[var(--wn-ink-variant)]">
              <span>{t('platformFeeLabel')}</span>
              <span className="font-mono-num">S/ {fee.toFixed(2)}</span>
            </div>
            <div className="flex justify-between font-bold text-sm text-[var(--wn-ink)] pt-2 border-t border-[var(--wn-outline-variant)]/40">
              <span>{t('totalAmount')}</span>
              <span className="font-mono-num text-[var(--wn-primary)]">
                S/ {job.price.toFixed(2)}
              </span>
            </div>
          </div>

          {job.customerSignature && (
            <div className="rounded-[14px] border border-dashed border-[var(--wn-outline-variant)] bg-[var(--wn-surface-low)]/50 p-3 space-y-1.5 text-center">
              <img
                src={job.customerSignature.dataUrl}
                alt={job.customerSignature.signerName}
                className="h-16 mx-auto object-contain bg-white rounded-[8px] px-2"
              />
              <div className="text-[11px] text-[var(--wn-ink-variant)]">
                <span className="font-semibold text-[var(--wn-ink)]">
                  {job.customerSignature.signerName}
                </span>{' '}
                • {t('signatureSavedBadge')} ({job.customerSignature.signedAt})
              </div>
            </div>
          )}

          {/* Actions */}
          <div className="wn-no-print grid grid-cols-2 gap-2.5 pt-1">
            <Button variant="secondary" onClick={handleCopy}>
              {copied ? <Check className="w-4 h-4 text-[var(--wn-success)]" /> : <Copy className="w-4 h-4" />}
              <span>{copied ? t('copied') : t('copySummary')}</span>
            </Button>
            <Button onClick={() => window.print()}>
              <Printer className="w-4 h-4" />
              <span>{t('printReceipt')}</span>
            </Button>
          </div>

          {onBookAgain && (
            <Button
              variant="soft"
              className="wn-no-print w-full"
              onClick={() => {
                onClose();
                onBookAgain(job);
              }}
            >
              <RotateCcw className="w-4 h-4" />
              <span>{t('bookAgain')}</span>
            </Button>
          )}
        </div>
      </div>
    </div>
  );
}
