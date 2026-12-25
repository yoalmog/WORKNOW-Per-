import { useMemo, useState } from 'react';
import { ArrowLeft, ChevronDown, HelpCircle, LifeBuoy, Search } from 'lucide-react';
import { COPY, FAQ_ITEMS } from '../data/worknowData';
import type { Locale } from '../types/database';
import { Button } from './ui';

type Props = {
  locale: Locale;
  onBack: () => void;
  onOpenSupport: () => void;
};

export function HelpCenterView({ locale, onBack, onOpenSupport }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [query, setQuery] = useState('');
  const [openId, setOpenId] = useState<string | null>(FAQ_ITEMS[0]?.id ?? null);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return FAQ_ITEMS;
    return FAQ_ITEMS.filter(
      (item) =>
        item.q[locale].toLowerCase().includes(q) ||
        item.a[locale].toLowerCase().includes(q),
    );
  }, [query, locale]);

  return (
    <div className="max-w-2xl mx-auto space-y-5">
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
            {t('helpCenterTitle')}
          </h1>
          <p className="text-xs text-[var(--wn-ink-variant)]">{t('helpCenterSub')}</p>
        </div>
      </div>

      {/* Search bar */}
      <div className="flex items-center rounded-full bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/60 px-4 py-2.5 shadow-[var(--wn-shadow-sm)] focus-within:ring-2 focus-within:ring-[var(--wn-primary)]">
        <Search className="w-4 h-4 text-[var(--wn-primary)] me-2.5 shrink-0" />
        <input
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder={t('helpSearchPlaceholder')}
          className="flex-1 bg-transparent border-0 p-0 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-none"
        />
      </div>

      {/* FAQ accordion */}
      <div className="space-y-2.5">
        {filtered.length === 0 ? (
          <div className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-8 text-center text-sm text-[var(--wn-ink-variant)]">
            {t('noFaqResults')}
          </div>
        ) : (
          filtered.map((item) => {
            const expanded = openId === item.id;
            return (
              <div
                key={item.id}
                className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-sm)] overflow-hidden"
              >
                <button
                  type="button"
                  onClick={() => setOpenId(expanded ? null : item.id)}
                  className="w-full px-4 py-3.5 flex items-center justify-between gap-3 text-start hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
                >
                  <span className="flex items-center gap-2.5 text-sm font-semibold text-[var(--wn-ink)]">
                    <HelpCircle className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
                    <span>{item.q[locale]}</span>
                  </span>
                  <ChevronDown
                    className={`w-4 h-4 text-[var(--wn-ink-variant)] transition-transform shrink-0 ${
                      expanded ? 'rotate-180' : ''
                    }`}
                  />
                </button>
                {expanded && (
                  <div className="px-4 pb-4 ps-11 text-sm text-[var(--wn-ink-variant)] leading-relaxed">
                    {item.a[locale]}
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>

      {/* Contact support CTA */}
      <section className="rounded-[18px] bg-[var(--wn-secondary-container)]/50 border border-[var(--wn-primary)]/25 p-5 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="w-10 h-10 rounded-full bg-[var(--wn-primary)] text-white inline-flex items-center justify-center shrink-0">
            <LifeBuoy className="w-5 h-5" />
          </span>
          <div>
            <div className="font-semibold text-sm text-[var(--wn-ink)]">{t('helpNeedMore')}</div>
            <div className="text-xs text-[var(--wn-ink-variant)]">WORKNOW Perú Support</div>
          </div>
        </div>
        <Button size="sm" onClick={onOpenSupport}>
          {t('helpOpenSupport')}
        </Button>
      </section>
    </div>
  );
}
