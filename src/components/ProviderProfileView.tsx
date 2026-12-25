import { useMemo, useState } from 'react';
import { ArrowLeft, BadgeCheck, Calendar, MapPin, Maximize2, Share2, ShieldCheck, Star } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Locale, Provider } from '../types/database';
import { PhotoGalleryModal, type GalleryPhotoItem } from './PhotoGalleryModal';
import { Button, ProviderAvatar } from './ui';

type Props = {
  locale: Locale;
  provider: Provider;
  onBack: () => void;
  onRequestService: (provider: Provider) => void;
};

export function ProviderProfileView({ locale, provider, onBack, onRequestService }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [tab, setTab] = useState<'works' | 'reviews'>('works');
  const [galleryIndex, setGalleryIndex] = useState<number | null>(null);

  const galleryItems = useMemo<GalleryPhotoItem[]>(() => {
    const portfolioItems: GalleryPhotoItem[] = provider.portfolio.map((item) => ({
      id: item.id,
      imageUrl: item.imageUrl,
      title: item.title,
      subtitle: item.district,
    }));
    const reviewItems: GalleryPhotoItem[] = provider.reviews.flatMap((rv) =>
      (rv.photoUrls ?? []).map((url, idx) => ({
        id: `${rv.id}-photo-${idx}`,
        imageUrl: url,
        title: `${rv.author} • ${rv.rating} ★`,
        subtitle: rv.dateLabel,
      })),
    );
    return [...portfolioItems, ...reviewItems];
  }, [provider.portfolio, provider.reviews]);

  const openGalleryById = (id: string) => {
    const idx = galleryItems.findIndex((g) => g.id === id);
    if (idx >= 0) setGalleryIndex(idx);
  };

  return (
    <div className="flex flex-col gap-5 pb-20">
      {/* Curved Teal Identity Header */}
      <div className="rounded-[24px] bg-[var(--wn-primary-container)] text-white p-5 sm:p-7 shadow-[var(--wn-shadow-md)] space-y-5">
        <div className="flex items-center justify-between">
          <button
            type="button"
            onClick={onBack}
            aria-label={t('back')}
            className="w-9 h-9 rounded-full bg-[var(--wn-primary)]/60 inline-flex items-center justify-center hover:bg-[var(--wn-primary)] transition cursor-pointer"
          >
            <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
          </button>
          <span className="text-xs font-semibold text-[#FFEDD5]">{t('providerProfile')}</span>
          <button
            type="button"
            aria-label="Share"
            onClick={() => navigator.clipboard?.writeText(window.location.href).catch(() => undefined)}
            className="w-9 h-9 rounded-full bg-[var(--wn-primary)]/60 inline-flex items-center justify-center hover:bg-[var(--wn-primary)] transition cursor-pointer"
          >
            <Share2 className="w-4 h-4" />
          </button>
        </div>

        <div className="flex flex-col items-center text-center gap-2.5">
          <ProviderAvatar
            provider={provider}
            size={84}
            showVerified
            ringClass="ring-4 ring-white shadow-md"
          />
          <div>
            <h1 className="font-display text-[24px] font-bold">{provider.name}</h1>
            <p className="text-sm text-[#FFEDD5]">
              {provider.trade} • {provider.district}
            </p>
          </div>
          <div className="inline-flex items-center gap-1.5 text-sm tabular-nums">
            <Star className="w-4 h-4 fill-[#F59E0B] text-[#F59E0B]" />
            <span className="font-bold">{provider.rating.toFixed(1)}</span>
            <span className="text-[#FFEDD5] text-xs">
              ({provider.reviewCount} {t('reviews')})
            </span>
          </div>

          {/* 3 Key Metrics */}
          <div className="w-full max-w-md grid grid-cols-3 gap-2 pt-4 mt-1 border-t border-white/20">
            <div>
              <div className="font-display text-[18px] font-bold tabular-nums">
                {provider.jobs}
              </div>
              <div className="text-xs text-[#FFEDD5]">{t('jobsLabel')}</div>
            </div>
            <div>
              <div className="font-display text-[18px] font-bold tabular-nums">
                {provider.satisfaction}%
              </div>
              <div className="text-xs text-[#FFEDD5]">{t('satisfactionLabel')}</div>
            </div>
            <div>
              <div className="font-display text-[18px] font-bold tabular-nums">
                {provider.experienceYears} {t('years')}
              </div>
              <div className="text-xs text-[#FFEDD5]">{t('experienceLabel')}</div>
            </div>
          </div>
        </div>
      </div>

      {/* DNI & Background Check Verification Details */}
      <section className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-primary)]/25 p-4 sm:p-5 shadow-[var(--wn-shadow-sm)] space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <span className="w-8 h-8 rounded-full bg-[#DCFCE7] text-[#15803D] inline-flex items-center justify-center shrink-0">
              <ShieldCheck className="w-4 h-4" />
            </span>
            <h2 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
              {t('dniCardTitle')}
            </h2>
          </div>
          <span className="rounded-full bg-[#DCFCE7] text-[#15803D] px-2.5 py-0.5 text-[11px] font-bold">
            {provider.verified ? t('dniCheckedBadge') : t('dniPendingBadge')}
          </span>
        </div>

        <div className="grid gap-2.5 sm:grid-cols-2">
          <div className="rounded-[12px] bg-[var(--wn-surface-low)] px-3.5 py-2.5 flex items-center justify-between gap-2">
            <div className="min-w-0">
              <div className="text-[11px] text-[var(--wn-ink-variant)]">{t('dniReniecLabel')}</div>
              <div className="font-mono-num text-sm font-bold text-[var(--wn-ink)]">
                {provider.dniMasked ?? '•••• 4109'}
              </div>
            </div>
            <BadgeCheck className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
          </div>

          <div className="rounded-[12px] bg-[var(--wn-surface-low)] px-3.5 py-2.5 flex items-center justify-between gap-2">
            <div className="min-w-0">
              <div className="text-[11px] text-[var(--wn-ink-variant)]">{t('dniPoliceLabel')}</div>
              <div className="text-sm font-bold text-[#15803D]">
                {provider.backgroundChecked !== false ? t('dniCheckedBadge') : t('dniPendingBadge')}
              </div>
            </div>
            <ShieldCheck className="w-4 h-4 text-[#15803D] shrink-0" />
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-[11px] text-[var(--wn-ink-variant)] pt-0.5">
          <span className="inline-flex items-center gap-1">
            <Calendar className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
            <span>
              {t('dniVerifiedOn')} {provider.verifiedDate ?? '2026-10-01'}
            </span>
          </span>
          <span className="inline-flex items-center gap-1">
            <MapPin className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
            <span>
              {t('dniRegisteredZone')}: {provider.district}, {provider.city.split(',')[0]}
            </span>
          </span>
        </div>
      </section>

      {/* Tabs */}
      <div role="tablist" className="grid grid-cols-2 border-b border-[var(--wn-outline-variant)]/50">
        <button
          type="button"
          role="tab"
          aria-selected={tab === 'works'}
          onClick={() => setTab('works')}
          className={`pb-3 text-sm font-semibold border-b-2 transition cursor-pointer ${
            tab === 'works'
              ? 'border-[var(--wn-primary)] text-[var(--wn-primary)]'
              : 'border-transparent text-[var(--wn-ink-variant)]'
          }`}
        >
          {t('worksDone')}
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={tab === 'reviews'}
          onClick={() => setTab('reviews')}
          className={`pb-3 text-sm font-semibold border-b-2 transition cursor-pointer ${
            tab === 'reviews'
              ? 'border-[var(--wn-primary)] text-[var(--wn-primary)]'
              : 'border-transparent text-[var(--wn-ink-variant)]'
          }`}
        >
          {t('reviews')} ({provider.reviewCount})
        </button>
      </div>

      {tab === 'works' ? (
        <div className="space-y-4">
          <div className="grid grid-cols-2 sm:grid-cols-3 gap-3.5">
            {provider.portfolio.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => openGalleryById(item.id)}
                className="group rounded-[16px] overflow-hidden bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-sm)] text-start transition hover:shadow-[var(--wn-shadow-md)] hover:-translate-y-0.5 cursor-pointer"
              >
                <div className="relative h-32 bg-[var(--wn-surface-mid)] overflow-hidden">
                  <img
                    src={item.imageUrl}
                    alt={item.title}
                    className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
                    onError={(e) => {
                      (e.currentTarget as HTMLImageElement).style.display = 'none';
                    }}
                  />
                  <span className="absolute top-2 end-2 w-7 h-7 rounded-full bg-black/50 text-white opacity-0 group-hover:opacity-100 transition-opacity inline-flex items-center justify-center">
                    <Maximize2 className="w-3.5 h-3.5" />
                  </span>
                </div>
                <div className="p-2.5">
                  <div className="text-xs font-semibold text-[var(--wn-ink)] truncate">
                    {item.title}
                  </div>
                  <div className="text-[11px] text-[var(--wn-ink-variant)] truncate">
                    {item.district}
                  </div>
                </div>
              </button>
            ))}
          </div>

          <div className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1.5">
            <h2 className="text-[15px] font-semibold text-[var(--wn-ink)]">{t('aboutService')}</h2>
            <p className="text-sm text-[var(--wn-ink-variant)] leading-relaxed">{provider.bio}</p>
          </div>
        </div>
      ) : (
        <div className="space-y-3">
          {provider.reviews.map((rv) => (
            <article
              key={rv.id}
              className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-2"
            >
              <div className="flex items-center justify-between gap-2">
                <span className="font-semibold text-sm text-[var(--wn-ink)]">{rv.author}</span>
                <span className="text-xs text-[var(--wn-ink-variant)]">{rv.dateLabel}</span>
              </div>
              <div className="flex items-center gap-0.5">
                {Array.from({ length: 5 }).map((_, i) => (
                  <Star
                    key={i}
                    className={`w-4 h-4 ${
                      i < rv.rating
                        ? 'fill-[#F59E0B] text-[#F59E0B]'
                        : 'text-[var(--wn-outline-variant)]'
                    }`}
                  />
                ))}
              </div>
              <p className="text-sm text-[var(--wn-ink-variant)] leading-relaxed">{rv.comment}</p>
              {rv.photoUrls && rv.photoUrls.length > 0 && (
                <div className="flex flex-wrap gap-2 pt-1">
                  {rv.photoUrls.map((url, idx) => (
                    <button
                      key={`${rv.id}-img-${idx}`}
                      type="button"
                      onClick={() => openGalleryById(`${rv.id}-photo-${idx}`)}
                      aria-label={`${rv.author} photo ${idx + 1}`}
                      className="group relative w-16 h-16 rounded-[10px] overflow-hidden border border-[var(--wn-outline-variant)]/50 bg-[var(--wn-surface-mid)] cursor-pointer"
                    >
                      <img
                        src={url}
                        alt=""
                        className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-110"
                      />
                    </button>
                  ))}
                </div>
              )}
            </article>
          ))}
        </div>
      )}

      <div className="pt-2">
        <Button size="lg" className="w-full" onClick={() => onRequestService(provider)}>
          {t('requestService')}
        </Button>
      </div>

      {galleryIndex !== null && (
        <PhotoGalleryModal
          locale={locale}
          items={galleryItems}
          initialIndex={galleryIndex}
          providerName={provider.name}
          onClose={() => setGalleryIndex(null)}
        />
      )}
    </div>
  );
}
