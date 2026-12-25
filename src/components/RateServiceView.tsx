import { useState } from 'react';
import { ArrowLeft, BadgeCheck, Star } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Job, Locale, Provider } from '../types/database';
import { Button, ProviderAvatar } from './ui';
import { PhotoPicker } from './PhotoPicker';

type Props = {
  locale: Locale;
  job: Job | null;
  provider: Provider;
  onBack: () => void;
  onSubmitReview: (rating: number, comment: string, photoUrls: string[]) => void;
};

const RATING_LABELS: Record<Locale, Record<number, string>> = {
  es: {
    1: '1 de 5 — Necesita mejorar',
    2: '2 de 5 — Regular',
    3: '3 de 5 — Aceptable',
    4: '4 de 5 — Muy buen servicio',
    5: '5 de 5 — Excelente trabajo',
  },
  en: {
    1: '1 of 5 — Needs improvement',
    2: '2 of 5 — Fair',
    3: '3 of 5 — Good',
    4: '4 of 5 — Very good service',
    5: '5 of 5 — Excellent work',
  },
  he: {
    1: '1 מתוך 5 — דורש שיפור',
    2: '2 מתוך 5 — סביר',
    3: '3 מתוך 5 — טוב',
    4: '4 מתוך 5 — שירות מצוין',
    5: '5 מתוך 5 — עבודה מעולה',
  },
};

export function RateServiceView({ locale, job, provider, onBack, onSubmitReview }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [photos, setPhotos] = useState<string[]>(job?.photos ?? []);
  const [submitted, setSubmitted] = useState(false);

  if (submitted) {
    return (
      <div className="max-w-lg mx-auto rounded-[24px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-8 shadow-[var(--wn-shadow-md)] text-center space-y-4 my-6">
        <div className="w-16 h-16 rounded-full bg-[var(--wn-success-container)] text-[var(--wn-success)] flex items-center justify-center mx-auto">
          <BadgeCheck className="w-9 h-9" />
        </div>
        <h1 className="font-display text-[24px] font-bold text-[var(--wn-ink)]">
          {t('reviewThanks')}
        </h1>
        <p className="text-sm text-[var(--wn-ink-variant)] leading-relaxed">
          {t('reviewThanksSub')}
        </p>
        <Button size="lg" className="w-full" onClick={onBack}>
          {t('backHome')}
        </Button>
      </div>
    );
  }

  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        onSubmitReview(rating, comment.trim(), photos);
        setSubmitted(true);
      }}
      className="max-w-xl mx-auto space-y-5"
    >
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onBack}
          aria-label={t('back')}
          className="w-9 h-9 rounded-full inline-flex items-center justify-center text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
        >
          <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
        </button>
        <h1 className="font-display text-[22px] font-bold text-[var(--wn-ink)]">
          {t('rateService')}
        </h1>
      </div>

      <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] flex items-center gap-3.5">
        <ProviderAvatar provider={provider} size={56} />
        <div className="flex-1 min-w-0">
          <div className="flex items-center justify-between gap-2">
            <h2 className="font-semibold text-[15px] text-[var(--wn-ink)] truncate">
              {provider.name}
            </h2>
            <span className="rounded-full bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-2.5 py-0.5 text-[11px] font-semibold">
              {t('statusCompleted')}
            </span>
          </div>
          <p className="text-xs text-[var(--wn-ink-variant)] truncate">
            {job?.title ?? provider.trade}
          </p>
          <p className="font-mono-num text-xs text-[var(--wn-primary)] mt-1">
            {job?.paymentMethod === 'digital' ? t('digital') : t('cash')} • S/ {job?.price ?? 180}
          </p>
        </div>
      </article>

      <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-6 shadow-[var(--wn-shadow-sm)] flex flex-col items-center text-center gap-3">
        <h2 className="font-semibold text-[16px] text-[var(--wn-ink)]">{t('howWasExperience')}</h2>
        <div className="flex items-center gap-2" role="radiogroup">
          {[1, 2, 3, 4, 5].map((star) => (
            <button
              key={star}
              type="button"
              onClick={() => setRating(star)}
              aria-label={`${star} stars`}
              className="p-1 transition hover:scale-110 cursor-pointer"
            >
              <Star
                className={`w-9 h-9 transition ${
                  star <= rating
                    ? 'fill-[#F59E0B] text-[#F59E0B]'
                    : 'text-[var(--wn-outline-variant)]'
                }`}
              />
            </button>
          ))}
        </div>
        <p className="text-xs font-semibold text-[var(--wn-primary)]">
          {RATING_LABELS[locale][rating]}
        </p>
      </section>

      <div className="space-y-2">
        <label className="text-sm font-semibold text-[var(--wn-ink)]">{t('yourReview')}</label>
        <textarea
          rows={4}
          value={comment}
          onChange={(e) => setComment(e.target.value)}
          placeholder={t('reviewHint')}
          className="w-full rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 p-3.5 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] shadow-[var(--wn-shadow-sm)] focus:outline-2 focus:outline-[var(--wn-primary)]"
        />
      </div>

      <PhotoPicker
        locale={locale}
        photos={photos}
        onChange={setPhotos}
        label={t('resultPhotos')}
        compact
        maxCount={4}
      />

      <Button type="submit" size="lg" className="w-full">
        {t('submitReview')}
      </Button>
    </form>
  );
}
