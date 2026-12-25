import { ShieldCheck, Star, X } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Locale, Provider } from '../types/database';
import { Button, ProviderAvatar } from './ui';

type Props = {
  locale: Locale;
  providers: Provider[];
  onClose: () => void;
  onRequestService: (pro: Provider) => void;
  onRemove: (id: string) => void;
};

export function CompareProsModal({
  locale,
  providers,
  onClose,
  onRequestService,
  onRemove,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';

  const bestRating = Math.max(...providers.map((p) => p.rating));
  const bestJobs = Math.max(...providers.map((p) => p.jobs));
  const bestExp = Math.max(...providers.map((p) => p.experienceYears));

  return (
    <div
      dir={isRtl ? 'rtl' : 'ltr'}
      className="fixed inset-0 z-50 bg-black/55 backdrop-blur-[2px] flex items-center justify-center p-4"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-3xl max-h-[90vh] overflow-y-auto rounded-[24px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-lg)] p-5 sm:p-6 space-y-5"
      >
        <div className="flex items-center justify-between gap-3">
          <h2 className="font-display text-xl font-bold text-[var(--wn-ink)]">
            {t('compareTitle')} ({providers.length})
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label={t('close')}
            className="w-8 h-8 rounded-full bg-[var(--wn-surface-low)] text-[var(--wn-ink)] inline-flex items-center justify-center cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full border-collapse text-sm">
            <thead>
              <tr className="border-b border-[var(--wn-outline-variant)]/40">
                <th className="py-3 pe-3 text-start text-xs font-semibold text-[var(--wn-ink-variant)] w-36" />
                {providers.map((p) => (
                  <th key={p.id} className="py-3 px-3 text-center min-w-[165px]">
                    <div className="flex flex-col items-center gap-2 relative">
                      <button
                        type="button"
                        onClick={() => onRemove(p.id)}
                        aria-label={t('close')}
                        className="absolute top-0 end-1 w-6 h-6 rounded-full bg-[var(--wn-surface-low)] text-[var(--wn-ink-variant)] hover:text-[var(--wn-error)] inline-flex items-center justify-center cursor-pointer"
                      >
                        <X className="w-3.5 h-3.5" />
                      </button>
                      <ProviderAvatar provider={p} size={52} showVerified={p.verified} />
                      <div className="font-semibold text-[var(--wn-ink)]">{p.name}</div>
                      <div className="text-[11px] font-normal text-[var(--wn-ink-variant)] truncate max-w-[150px]">
                        {p.trade}
                      </div>
                    </div>
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-[var(--wn-outline-variant)]/25">
              <tr>
                <td className="py-3 pe-3 text-xs font-semibold text-[var(--wn-ink-variant)]">
                  {t('compareRating')}
                </td>
                {providers.map((p) => (
                  <td key={p.id} className="py-3 px-3 text-center">
                    <span
                      className={`inline-flex items-center gap-1 font-mono-num font-bold ${
                        p.rating === bestRating ? 'text-[#15803D]' : 'text-[var(--wn-ink)]'
                      }`}
                    >
                      <Star className="w-3.5 h-3.5 fill-[#F59E0B] text-[#F59E0B]" />
                      {p.rating.toFixed(1)} ({p.reviewCount})
                    </span>
                  </td>
                ))}
              </tr>
              <tr>
                <td className="py-3 pe-3 text-xs font-semibold text-[var(--wn-ink-variant)]">
                  {t('compareJobs')}
                </td>
                {providers.map((p) => (
                  <td
                    key={p.id}
                    className={`py-3 px-3 text-center font-mono-num font-bold ${
                      p.jobs === bestJobs ? 'text-[#15803D]' : 'text-[var(--wn-ink)]'
                    }`}
                  >
                    {p.jobs}
                  </td>
                ))}
              </tr>
              <tr>
                <td className="py-3 pe-3 text-xs font-semibold text-[var(--wn-ink-variant)]">
                  {t('compareSatisfaction')}
                </td>
                {providers.map((p) => (
                  <td key={p.id} className="py-3 px-3 text-center font-mono-num font-semibold">
                    {p.satisfaction}%
                  </td>
                ))}
              </tr>
              <tr>
                <td className="py-3 pe-3 text-xs font-semibold text-[var(--wn-ink-variant)]">
                  {t('compareExperience')}
                </td>
                {providers.map((p) => (
                  <td
                    key={p.id}
                    className={`py-3 px-3 text-center font-semibold ${
                      p.experienceYears === bestExp ? 'text-[#15803D]' : 'text-[var(--wn-ink)]'
                    }`}
                  >
                    {p.experienceYears} {t('years')}
                  </td>
                ))}
              </tr>
              <tr>
                <td className="py-3 pe-3 text-xs font-semibold text-[var(--wn-ink-variant)]">
                  {t('compareEta')}
                </td>
                {providers.map((p) => (
                  <td key={p.id} className="py-3 px-3 text-center font-mono-num text-xs">
                    {p.eta} • {p.distance}
                  </td>
                ))}
              </tr>
              <tr>
                <td className="py-3 pe-3 text-xs font-semibold text-[var(--wn-ink-variant)]">
                  {t('compareDni')}
                </td>
                {providers.map((p) => (
                  <td key={p.id} className="py-3 px-3 text-center">
                    <span className="inline-flex items-center gap-1 rounded-full bg-[#DCFCE7] text-[#15803D] px-2.5 py-0.5 text-[11px] font-bold">
                      <ShieldCheck className="w-3.5 h-3.5" />
                      {p.verified ? t('dniCheckedBadge') : t('dniPendingBadge')}
                    </span>
                  </td>
                ))}
              </tr>
              <tr>
                <td className="py-3 pe-3" />
                {providers.map((p) => (
                  <td key={p.id} className="py-3 px-2 text-center">
                    <Button
                      size="sm"
                      className="w-full"
                      onClick={() => {
                        onClose();
                        onRequestService(p);
                      }}
                    >
                      {t('requestService')}
                    </Button>
                  </td>
                ))}
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
