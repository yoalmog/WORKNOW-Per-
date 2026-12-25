import { useEffect, useMemo, useRef, useState } from 'react';
import { Briefcase, HelpCircle, Package, Search, User, X } from 'lucide-react';
import { COPY, FAQ_ITEMS, money, SERVICE_BUNDLES, type ServiceBundle } from '../data/worknowData';
import type { Job, Locale, Provider } from '../types/database';

type Props = {
  open: boolean;
  locale: Locale;
  city: string;
  providers: Provider[];
  jobs: Job[];
  onClose: () => void;
  onSelectProvider: (pro: Provider) => void;
  onSelectJob: (jobId: string) => void;
  onSelectBundle: (bundle: ServiceBundle) => void;
  onOpenHelp: () => void;
};

export function GlobalSearchModal({
  open,
  locale,
  city,
  providers,
  jobs,
  onClose,
  onSelectProvider,
  onSelectJob,
  onSelectBundle,
  onOpenHelp,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [query, setQuery] = useState('');
  const inputRef = useRef<HTMLInputElement | null>(null);
  const isLima = city.toLowerCase().includes('lima');

  useEffect(() => {
    if (open) {
      setQuery('');
      window.setTimeout(() => inputRef.current?.focus(), 40);
    }
  }, [open]);

  const q = query.trim().toLowerCase();

  const matchedPros = useMemo(
    () =>
      providers
        .filter((p) => !q || `${p.name} ${p.trade} ${p.district}`.toLowerCase().includes(q))
        .slice(0, 4),
    [providers, q],
  );

  const matchedJobs = useMemo(
    () =>
      jobs
        .filter((j) => !q || `${j.id} ${j.title} ${j.district} ${j.category}`.toLowerCase().includes(q))
        .slice(0, 4),
    [jobs, q],
  );

  const matchedBundles = useMemo(
    () =>
      SERVICE_BUNDLES.filter(
        (b) => !q || `${b.title[locale]} ${b.description[locale]}`.toLowerCase().includes(q),
      ).slice(0, 3),
    [locale, q],
  );

  const matchedFaqs = useMemo(
    () =>
      FAQ_ITEMS.filter(
        (f) => !q || `${f.q[locale]} ${f.a[locale]}`.toLowerCase().includes(q),
      ).slice(0, 3),
    [locale, q],
  );

  if (!open) return null;

  const hasResults =
    matchedPros.length > 0 ||
    matchedJobs.length > 0 ||
    matchedBundles.length > 0 ||
    matchedFaqs.length > 0;

  return (
    <div
      dir={isRtl ? 'rtl' : 'ltr'}
      className="fixed inset-0 z-50 bg-black/55 backdrop-blur-[2px] flex items-start justify-center p-4 pt-14 sm:pt-20"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-xl rounded-[22px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/50 shadow-2xl overflow-hidden"
      >
        <div className="flex items-center gap-3 px-4 py-3.5 border-b border-[var(--wn-outline-variant)]/40">
          <Search className="w-5 h-5 text-[var(--wn-primary)] shrink-0" />
          <input
            ref={inputRef}
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={t('globalSearchPlaceholder')}
            className="flex-1 bg-transparent border-0 p-0 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-none"
          />
          <button
            type="button"
            onClick={onClose}
            aria-label={t('close')}
            className="w-7 h-7 rounded-full hover:bg-[var(--wn-surface-low)] text-[var(--wn-ink-variant)] inline-flex items-center justify-center cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="max-h-[60vh] overflow-y-auto p-3 space-y-4">
          {!hasResults ? (
            <div className="py-10 text-center text-sm text-[var(--wn-ink-variant)]">
              {t('globalSearchEmpty')}
            </div>
          ) : (
            <>
              {matchedPros.length > 0 && (
                <div className="space-y-1">
                  <div className="px-2 text-[11px] font-bold uppercase tracking-wide text-[var(--wn-ink-variant)]">
                    {t('globalSearchPros')}
                  </div>
                  {matchedPros.map((pro) => (
                    <button
                      key={pro.id}
                      type="button"
                      onClick={() => {
                        onClose();
                        onSelectProvider(pro);
                      }}
                      className="w-full rounded-[12px] px-3 py-2 flex items-center justify-between gap-3 hover:bg-[var(--wn-surface-low)] text-start cursor-pointer"
                    >
                      <span className="flex items-center gap-2.5 min-w-0">
                        <User className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
                        <span className="truncate text-sm font-semibold text-[var(--wn-ink)]">
                          {pro.name}
                        </span>
                      </span>
                      <span className="text-xs text-[var(--wn-ink-variant)] shrink-0">
                        {pro.trade}
                      </span>
                    </button>
                  ))}
                </div>
              )}

              {matchedBundles.length > 0 && (
                <div className="space-y-1">
                  <div className="px-2 text-[11px] font-bold uppercase tracking-wide text-[var(--wn-ink-variant)]">
                    {t('globalSearchBundles')}
                  </div>
                  {matchedBundles.map((bundle) => (
                    <button
                      key={bundle.id}
                      type="button"
                      onClick={() => {
                        onClose();
                        onSelectBundle(bundle);
                      }}
                      className="w-full rounded-[12px] px-3 py-2 flex items-center justify-between gap-3 hover:bg-[var(--wn-surface-low)] text-start cursor-pointer"
                    >
                      <span className="flex items-center gap-2.5 min-w-0">
                        <Package className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
                        <span className="truncate text-sm font-semibold text-[var(--wn-ink)]">
                          {bundle.title[locale]}
                        </span>
                      </span>
                      <span className="font-mono-num text-xs font-bold text-[var(--wn-primary)] shrink-0">
                        {money(isLima ? bundle.limaPrice : bundle.cuscoPrice)}
                      </span>
                    </button>
                  ))}
                </div>
              )}

              {matchedJobs.length > 0 && (
                <div className="space-y-1">
                  <div className="px-2 text-[11px] font-bold uppercase tracking-wide text-[var(--wn-ink-variant)]">
                    {t('globalSearchJobs')}
                  </div>
                  {matchedJobs.map((job) => (
                    <button
                      key={job.id}
                      type="button"
                      onClick={() => {
                        onClose();
                        onSelectJob(job.id);
                      }}
                      className="w-full rounded-[12px] px-3 py-2 flex items-center justify-between gap-3 hover:bg-[var(--wn-surface-low)] text-start cursor-pointer"
                    >
                      <span className="flex items-center gap-2.5 min-w-0">
                        <Briefcase className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
                        <span className="truncate text-sm font-semibold text-[var(--wn-ink)]">
                          {job.title}
                        </span>
                      </span>
                      <span className="font-mono-num text-xs text-[var(--wn-ink-variant)] shrink-0">
                        {job.id}
                      </span>
                    </button>
                  ))}
                </div>
              )}

              {matchedFaqs.length > 0 && (
                <div className="space-y-1">
                  <div className="px-2 text-[11px] font-bold uppercase tracking-wide text-[var(--wn-ink-variant)]">
                    {t('globalSearchFaq')}
                  </div>
                  {matchedFaqs.map((faq) => (
                    <button
                      key={faq.id}
                      type="button"
                      onClick={() => {
                        onClose();
                        onOpenHelp();
                      }}
                      className="w-full rounded-[12px] px-3 py-2 flex items-center gap-2.5 hover:bg-[var(--wn-surface-low)] text-start cursor-pointer"
                    >
                      <HelpCircle className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
                      <span className="truncate text-xs font-medium text-[var(--wn-ink)]">
                        {faq.q[locale]}
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  );
}
