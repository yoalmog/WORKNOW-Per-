import { useState } from 'react';
import { ArrowLeft, ChevronRight } from 'lucide-react';
import { CATEGORIES, COPY } from '../data/worknowData';
import type { CategoryKey, Locale, Provider } from '../types/database';
import { AvailableBadge, CategoryIcon, ProviderAvatar, RatingInline } from './ui';

type Props = {
  locale: Locale;
  providers: Provider[];
  onBack: () => void;
  onSelectProvider: (pro: Provider) => void;
  onPostInCategory: (cat: CategoryKey) => void;
};

const ICON_BG: Record<CategoryKey, string> = {
  electricity: 'bg-amber-500/15 text-amber-600 dark:text-amber-400',
  plumbing: 'bg-sky-500/15 text-sky-600 dark:text-sky-400',
  repairs: 'bg-slate-500/15 text-slate-700 dark:text-slate-300',
  painting: 'bg-teal-500/15 text-teal-700 dark:text-teal-300',
  cleaning: 'bg-orange-500/15 text-orange-700 dark:text-orange-300',
  gardening: 'bg-emerald-500/15 text-emerald-700 dark:text-emerald-300',
};

export function CategoriesView({
  locale,
  providers,
  onBack,
  onSelectProvider,
  onPostInCategory,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [activeCat, setActiveCat] = useState<CategoryKey | null>(null);

  const matchingPros = activeCat
    ? providers.filter((p) => p.categoryKey === activeCat || p.categories.includes(CATEGORIES.find((c) => c.key === activeCat)?.name.es ?? ''))
    : providers;

  return (
    <div className="space-y-6">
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
            {t('categories')}
          </h1>
          <p className="text-xs text-[var(--wn-ink-variant)]">{t('categoriesSub')}</p>
        </div>
      </div>

      {/* Category Tile Grid matching mockup PNG */}
      <div className="grid grid-cols-2 sm:grid-cols-3 gap-3.5">
        {CATEGORIES.map((cat) => {
          const selected = activeCat === cat.key;
          return (
            <button
              key={cat.key}
              type="button"
              onClick={() => setActiveCat((prev) => (prev === cat.key ? null : cat.key))}
              className={`rounded-[18px] p-5 flex flex-col items-center justify-center text-center gap-2.5 border transition cursor-pointer shadow-[var(--wn-shadow-sm)] ${
                selected
                  ? 'border-[var(--wn-primary)] bg-[var(--wn-secondary-container)]/50'
                  : 'border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface)] hover:bg-[var(--wn-surface-low)]'
              }`}
            >
              <div className={`w-12 h-12 rounded-[14px] flex items-center justify-center ${ICON_BG[cat.key]}`}>
                <CategoryIcon categoryKey={cat.key} className="w-6 h-6" />
              </div>
              <div>
                <div className="font-semibold text-[15px] text-[var(--wn-ink)]">
                  {cat.name[locale]}
                </div>
                <div className="text-[11px] text-[var(--wn-ink-variant)] mt-0.5 tabular-nums">
                  {cat.count} {t('prosCount')}
                </div>
              </div>
            </button>
          );
        })}
      </div>

      <div className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
            {activeCat
              ? CATEGORIES.find((c) => c.key === activeCat)?.name[locale]
              : t('featuredPros')}
          </h2>
          {activeCat && (
            <button
              type="button"
              onClick={() => onPostInCategory(activeCat)}
              className="text-xs font-semibold text-[var(--wn-primary)] hover:underline cursor-pointer"
            >
              {t('publishJob')}
            </button>
          )}
        </div>

        <div className="grid gap-3 md:grid-cols-2">
          {matchingPros.map((pro) => (
            <button
              key={pro.id}
              type="button"
              onClick={() => onSelectProvider(pro)}
              className="w-full rounded-[16px] bg-[var(--wn-surface)] p-4 border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-sm)] flex items-center gap-3.5 text-start hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
            >
              <ProviderAvatar provider={pro} size={52} />
              <div className="flex-1 min-w-0 space-y-1">
                <div className="font-semibold text-[15px] text-[var(--wn-ink)] truncate">
                  {pro.name}
                </div>
                <div className="text-xs text-[var(--wn-ink-variant)] truncate">
                  {pro.trade} • {pro.district}
                </div>
                <div className="flex items-center justify-between gap-2">
                  <RatingInline rating={pro.rating} count={pro.reviewCount} />
                  <AvailableBadge label={t('available')} />
                </div>
              </div>
              <ChevronRight className={`w-4 h-4 text-[var(--wn-ink-variant)] shrink-0 ${isRtl ? 'rotate-180' : ''}`} />
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
