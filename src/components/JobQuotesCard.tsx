import { useMemo, useState } from 'react';
import { Award, CheckCircle2, Clock, Gavel, ShieldCheck, Star } from 'lucide-react';
import { COPY, money } from '../data/worknowData';
import type { Job, JobQuote, Locale, Mode } from '../types/database';
import { Button } from './ui';

type Props = {
  job: Job;
  mode: Mode;
  locale: Locale;
  onRequestSampleQuotes: (job: Job) => void;
  onAcceptQuote: (job: Job, quote: JobQuote) => void;
  onSubmitProviderQuote: (job: Job, price: number, eta: string, note: string) => void;
};

export function JobQuotesCard({
  job,
  mode,
  locale,
  onRequestSampleQuotes,
  onAcceptQuote,
  onSubmitProviderQuote,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const [priceInput, setPriceInput] = useState(String(job.price));
  const [etaInput, setEtaInput] = useState('25 min');
  const [noteInput, setNoteInput] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const quotes = job.quotes ?? [];
  const isOpenForBidding = job.status === 'searching' || job.status === 'published';

  const bestPrice = useMemo(
    () => (quotes.length > 1 ? Math.min(...quotes.map((q) => q.price)) : -1),
    [quotes],
  );
  const topRating = useMemo(
    () => (quotes.length > 1 ? Math.max(...quotes.map((q) => q.rating)) : -1),
    [quotes],
  );

  if (!isOpenForBidding && quotes.length === 0) return null;

  const handleSubmitBid = (e: React.FormEvent) => {
    e.preventDefault();
    const numeric = Math.max(20, Number(priceInput) || job.price);
    setSubmitting(true);
    window.setTimeout(() => {
      onSubmitProviderQuote(
        job,
        numeric,
        etaInput.trim() || '25 min',
        noteInput.trim(),
      );
      setNoteInput('');
      setSubmitting(false);
    }, 300);
  };

  return (
    <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/45 p-4 sm:p-5 shadow-[var(--wn-shadow-sm)] space-y-4">
      <div className="flex items-start justify-between gap-3 flex-wrap">
        <div className="space-y-0.5">
          <div className="flex items-center gap-2">
            <Gavel className="w-4 h-4 text-[var(--wn-primary)]" />
            <h3 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
              {t('quotesTitle')}
              {quotes.length > 0 && (
                <span className="ms-1.5 font-mono-num text-xs font-semibold text-[var(--wn-ink-variant)]">
                  ({quotes.length})
                </span>
              )}
            </h3>
          </div>
          <p className="text-xs text-[var(--wn-ink-variant)]">{t('quotesSub')}</p>
        </div>

        {mode === 'customer' && isOpenForBidding && quotes.length === 0 && (
          <Button size="sm" variant="soft" onClick={() => onRequestSampleQuotes(job)}>
            {t('requestQuotesBtn')}
          </Button>
        )}
      </div>

      {quotes.length === 0 ? (
        <div className="rounded-[12px] bg-[var(--wn-surface-low)]/70 border border-dashed border-[var(--wn-outline-variant)]/60 p-4 text-center text-xs text-[var(--wn-ink-variant)]">
          {t('quotesEmpty')}
        </div>
      ) : (
        <div className="space-y-2.5">
          {quotes.map((q) => {
            const isAccepted = q.status === 'accepted';
            const isDeclined = q.status === 'declined';
            return (
              <div
                key={q.id}
                className={`rounded-[14px] border p-3.5 transition ${
                  isAccepted
                    ? 'border-[var(--wn-success)]/50 bg-[var(--wn-success-container)]/35'
                    : isDeclined
                      ? 'border-[var(--wn-outline-variant)]/30 bg-[var(--wn-surface-low)]/40 opacity-65'
                      : 'border-[var(--wn-outline-variant)]/45 bg-[var(--wn-surface-low)]/45'
                }`}
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="min-w-0 space-y-1">
                    <div className="flex items-center gap-1.5 flex-wrap">
                      <span className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                        {q.providerName}
                      </span>
                      {q.verified && (
                        <ShieldCheck className="w-3.5 h-3.5 text-[var(--wn-success)] shrink-0" />
                      )}
                      {q.price === bestPrice && !isDeclined && (
                        <span className="rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-on-secondary-container)] px-2 py-0.5 text-[10px] font-bold">
                          {t('quoteBestPrice')}
                        </span>
                      )}
                      {q.rating === topRating && !isDeclined && (
                        <span className="inline-flex items-center gap-0.5 rounded-full bg-[#FEF3C7] text-[#92400E] px-2 py-0.5 text-[10px] font-bold">
                          <Award className="w-3 h-3" />
                          {t('quoteTopRated')}
                        </span>
                      )}
                    </div>
                    <div className="flex items-center gap-2 text-[11px] text-[var(--wn-ink-variant)] flex-wrap">
                      <span>{q.trade}</span>
                      <span>•</span>
                      <span className="inline-flex items-center gap-0.5 font-mono-num">
                        <Star className="w-3 h-3 fill-[#F59E0B] text-[#F59E0B]" />
                        {q.rating.toFixed(1)} ({q.reviewCount})
                      </span>
                      <span>•</span>
                      <span className="inline-flex items-center gap-0.5 font-mono-num">
                        <Clock className="w-3 h-3" />
                        {q.eta}
                      </span>
                    </div>
                    {q.note && (
                      <p className="text-xs text-[var(--wn-ink)] leading-relaxed pt-0.5">
                        {q.note}
                      </p>
                    )}
                  </div>

                  <div className="text-end shrink-0 space-y-2">
                    <div className="font-display text-lg font-bold text-[var(--wn-primary)] font-mono-num leading-none">
                      {money(q.price)}
                    </div>
                    {isAccepted ? (
                      <span className="inline-flex items-center gap-1 rounded-full bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-2.5 py-0.5 text-[11px] font-bold">
                        <CheckCircle2 className="w-3 h-3" />
                        {t('quoteStatusAccepted')}
                      </span>
                    ) : (
                      mode === 'customer' &&
                      isOpenForBidding &&
                      !isDeclined && (
                        <Button size="sm" onClick={() => onAcceptQuote(job, q)}>
                          {t('acceptQuoteBtn')}
                        </Button>
                      )
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {mode === 'provider' && isOpenForBidding && (
        <form
          onSubmit={handleSubmitBid}
          className="pt-3 border-t border-[var(--wn-outline-variant)]/35 space-y-2.5"
        >
          <div className="text-xs font-bold text-[var(--wn-ink)]">{t('submitQuoteTitle')}</div>
          <div className="grid grid-cols-2 gap-2">
            <label className="space-y-1 text-[11px] font-semibold text-[var(--wn-ink-variant)]">
              <span>{t('quotePriceLabel')}</span>
              <input
                type="number"
                min={20}
                step={5}
                value={priceInput}
                onChange={(e) => setPriceInput(e.target.value)}
                className="w-full min-h-[38px] rounded-[10px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3 font-mono-num text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
              />
            </label>
            <label className="space-y-1 text-[11px] font-semibold text-[var(--wn-ink-variant)]">
              <span>{t('quoteEtaLabel')}</span>
              <input
                type="text"
                value={etaInput}
                onChange={(e) => setEtaInput(e.target.value)}
                placeholder="20 min"
                className="w-full min-h-[38px] rounded-[10px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
              />
            </label>
          </div>
          <input
            type="text"
            value={noteInput}
            onChange={(e) => setNoteInput(e.target.value)}
            placeholder={t('quoteNotePlaceholder')}
            className="w-full min-h-[38px] rounded-[10px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3 text-xs text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
          <Button type="submit" size="sm" loading={submitting} className="w-full">
            {t('sendQuoteBtn')}
          </Button>
        </form>
      )}
    </section>
  );
}
