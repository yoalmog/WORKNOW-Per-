import { ArrowLeft, Heart, Scale } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Locale, Provider } from '../types/database';
import { AvailableBadge, Button, FavoriteButton, ProviderAvatar, RatingInline } from './ui';

type Props = {
  locale: Locale;
  providers: Provider[];
  favoriteIds: string[];
  compareIds?: string[];
  onToggleCompare?: (id: string) => void;
  onBack: () => void;
  onBrowse: () => void;
  onToggleFavorite: (id: string) => void;
  onSelectProvider: (pro: Provider) => void;
};

export function FavoritesView({
  locale,
  providers,
  favoriteIds,
  compareIds = [],
  onToggleCompare,
  onBack,
  onBrowse,
  onToggleFavorite,
  onSelectProvider,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const saved = providers.filter((p) => favoriteIds.includes(p.id));

  return (
    <div className="space-y-5">
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onBack}
          aria-label={t('back')}
          className="w-9 h-9 rounded-full inline-flex items-center justify-center text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
        >
          <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
        </button>
        <div>
          <h1 className="font-display text-[22px] font-bold text-[var(--wn-ink)]">
            {t('savedFavorites')}
          </h1>
          <p className="text-xs text-[var(--wn-ink-variant)]">{t('favoritesSub')}</p>
        </div>
      </div>

      {saved.length === 0 ? (
        <div className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-10 text-center space-y-4 shadow-[var(--wn-shadow-sm)]">
          <Heart className="w-10 h-10 text-[var(--wn-ink-subtle)] mx-auto" />
          <p className="text-sm text-[var(--wn-ink-variant)]">{t('noFavorites')}</p>
          <Button onClick={onBrowse}>{t('browsePros')}</Button>
        </div>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {saved.map((pro) => (
            <article
              key={pro.id}
              onClick={() => onSelectProvider(pro)}
              className="rounded-[16px] bg-[var(--wn-surface)] p-4 border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-sm)] flex items-start gap-3.5 hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
            >
              <ProviderAvatar provider={pro} size={56} />
              <div className="flex-1 min-w-0 space-y-1.5">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <h2 className="font-semibold text-[15px] text-[var(--wn-ink)] truncate">
                      {pro.name}
                    </h2>
                    <p className="text-xs text-[var(--wn-ink-variant)] truncate">
                      {pro.trade} • {pro.distance}
                    </p>
                  </div>
                  <FavoriteButton
                    active
                    label={pro.name}
                    onClick={(e) => {
                      e.stopPropagation();
                      onToggleFavorite(pro.id);
                    }}
                  />
                </div>
                <div className="flex items-center justify-between gap-2">
                  <RatingInline rating={pro.rating} count={pro.reviewCount} reviewsLabel={t('reviews')} />
                  <div className="flex items-center gap-1.5">
                    {onToggleCompare && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          onToggleCompare(pro.id);
                        }}
                        className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold border transition cursor-pointer inline-flex items-center gap-1 ${
                          compareIds.includes(pro.id)
                            ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)] border-[var(--wn-primary)]'
                            : 'bg-[var(--wn-surface-low)] text-[var(--wn-primary)] border-[var(--wn-primary)]/30 hover:bg-[var(--wn-secondary-container)]/60'
                        }`}
                      >
                        <Scale className="w-3 h-3" />
                        <span>{t('compareLabel')}</span>
                      </button>
                    )}
                    <AvailableBadge label={t('available')} />
                  </div>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
