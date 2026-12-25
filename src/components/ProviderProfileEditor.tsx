import { useState } from 'react';
import { Pencil, X } from 'lucide-react';
import { COPY, DISTRICTS_BY_CITY } from '../data/worknowData';
import type { Locale, PortfolioItem, Provider } from '../types/database';
import { PhotoPicker } from './PhotoPicker';
import { Button } from './ui';

type Props = {
  locale: Locale;
  provider: Provider;
  onSave: (patch: Partial<Provider>) => void;
  onClose: () => void;
};

export function ProviderProfileEditor({ locale, provider, onSave, onClose }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';

  const districts = DISTRICTS_BY_CITY[provider.city] ?? DISTRICTS_BY_CITY['Cusco, Perú'];
  const [name, setName] = useState(provider.name);
  const [trade, setTrade] = useState(provider.trade);
  const [district, setDistrict] = useState(provider.district);
  const [experienceYears, setExperienceYears] = useState(String(provider.experienceYears));
  const [bio, setBio] = useState(provider.bio);
  const [portfolioUrls, setPortfolioUrls] = useState<string[]>(
    provider.portfolio.map((p) => p.imageUrl),
  );

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const updatedPortfolio: PortfolioItem[] = portfolioUrls.map((url, idx) => {
      const existing = provider.portfolio.find((p) => p.imageUrl === url);
      return (
        existing ?? {
          id: `pf-edit-${Date.now()}-${idx}`,
          title: `${trade.trim() || provider.trade} #${idx + 1}`,
          district,
          imageUrl: url,
        }
      );
    });
    onSave({
      name: name.trim() || provider.name,
      trade: trade.trim() || provider.trade,
      district,
      experienceYears: Math.max(1, Number(experienceYears) || provider.experienceYears),
      bio: bio.trim() || provider.bio,
      portfolio: updatedPortfolio,
    });
    onClose();
  };

  return (
    <div
      dir={isRtl ? 'rtl' : 'ltr'}
      className="fixed inset-0 z-50 bg-black/55 backdrop-blur-[2px] flex items-center justify-center p-4"
      onClick={onClose}
    >
      <form
        onSubmit={handleSubmit}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-lg max-h-[90vh] overflow-y-auto rounded-[24px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-lg)] p-6 space-y-4"
      >
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <Pencil className="w-4 h-4 text-[var(--wn-primary)]" />
            <h2 className="font-display text-lg font-bold text-[var(--wn-ink)]">
              {t('editProfileTitle')}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label={t('close')}
            className="w-8 h-8 rounded-full bg-[var(--wn-surface-low)] text-[var(--wn-ink)] inline-flex items-center justify-center cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <label className="space-y-1 text-xs font-semibold text-[var(--wn-ink-variant)]">
            <span>{t('fullNameLabel')}</span>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full h-10 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
            />
          </label>
          <label className="space-y-1 text-xs font-semibold text-[var(--wn-ink-variant)]">
            <span>{t('tradeHeadlineLabel')}</span>
            <input
              type="text"
              value={trade}
              onChange={(e) => setTrade(e.target.value)}
              className="w-full h-10 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
            />
          </label>
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <label className="space-y-1 text-xs font-semibold text-[var(--wn-ink-variant)]">
            <span>{t('districtFilter')}</span>
            <select
              value={district}
              onChange={(e) => setDistrict(e.target.value)}
              className="w-full h-10 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
            >
              {districts.map((d) => (
                <option key={d} value={d}>
                  {d}
                </option>
              ))}
            </select>
          </label>
          <label className="space-y-1 text-xs font-semibold text-[var(--wn-ink-variant)]">
            <span>{t('experienceYearsLabel')}</span>
            <input
              type="number"
              min={1}
              max={45}
              value={experienceYears}
              onChange={(e) => setExperienceYears(e.target.value)}
              className="w-full h-10 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3 text-sm font-mono-num text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
            />
          </label>
        </div>

        <label className="space-y-1 text-xs font-semibold text-[var(--wn-ink-variant)] block">
          <span>{t('bioLabel')}</span>
          <textarea
            rows={3}
            value={bio}
            onChange={(e) => setBio(e.target.value)}
            className="w-full rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 p-3 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
        </label>

        <PhotoPicker
          locale={locale}
          photos={portfolioUrls}
          onChange={setPortfolioUrls}
          label={t('portfolioPhotosLabel')}
          maxCount={6}
        />

        <div className="flex gap-2.5 pt-2">
          <Button type="button" variant="secondary" className="flex-1" onClick={onClose}>
            {t('close')}
          </Button>
          <Button type="submit" className="flex-1">
            {t('saveProfileBtn')}
          </Button>
        </div>
      </form>
    </div>
  );
}
