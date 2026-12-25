import { useState } from 'react';
import { Check, PackagePlus, Plus, X } from 'lucide-react';
import { COPY, money } from '../data/worknowData';
import type { ExtraCostItem, Job, Locale, Mode } from '../types/database';
import { Button } from './ui';

type Props = {
  job: Job;
  mode: Mode;
  locale: Locale;
  readOnly?: boolean;
  onAddExtra: (label: string, qty: number, unitPrice: number) => void;
  onRespondExtra: (itemId: string, decision: 'approved' | 'rejected') => void;
};

export function ExtraItemsCard({
  job,
  mode,
  locale,
  readOnly = false,
  onAddExtra,
  onRespondExtra,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const [label, setLabel] = useState('');
  const [qty, setQty] = useState('1');
  const [unitPrice, setUnitPrice] = useState('');

  const items: ExtraCostItem[] = job.extraItems ?? [];
  const approvedTotal = items
    .filter((i) => i.status === 'approved')
    .reduce((sum, i) => sum + i.qty * i.unitPrice, 0);

  const canAdd = !readOnly && mode === 'provider';

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const clean = label.trim();
    const q = Math.max(1, Number(qty) || 1);
    const p = Number(unitPrice);
    if (!clean || !Number.isFinite(p) || p <= 0) return;
    onAddExtra(clean, q, p);
    setLabel('');
    setQty('1');
    setUnitPrice('');
  };

  if (items.length === 0 && !canAdd) return null;

  return (
    <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 sm:p-5 shadow-[var(--wn-shadow-sm)] space-y-3.5">
      <div className="flex items-start justify-between gap-3">
        <div className="space-y-0.5 min-w-0">
          <div className="flex items-center gap-2">
            <PackagePlus className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
            <h3 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
              {t('extraItemsTitle')}
            </h3>
          </div>
          <p className="text-xs text-[var(--wn-ink-variant)]">{t('extraItemsSub')}</p>
        </div>
        {approvedTotal > 0 && (
          <span className="rounded-full bg-[#DCFCE7] text-[#15803D] px-2.5 py-0.5 text-[11px] font-mono-num font-bold shrink-0">
            +{money(approvedTotal)}
          </span>
        )}
      </div>

      {/* Line items */}
      {items.length > 0 && (
        <div className="space-y-2">
          {items.map((item) => {
            const lineTotal = item.qty * item.unitPrice;
            return (
              <div
                key={item.id}
                className={`rounded-[14px] p-3 border flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 ${
                  item.status === 'approved'
                    ? 'bg-[#DCFCE7]/40 dark:bg-[#15803D]/15 border-[#15803D]/25'
                    : item.status === 'rejected'
                      ? 'bg-[var(--wn-surface-low)] border-[var(--wn-outline-variant)]/30 opacity-65'
                      : 'bg-[var(--wn-secondary-container)]/35 border-[var(--wn-primary)]/35'
                }`}
              >
                <div className="min-w-0 space-y-0.5">
                  <div className="text-sm font-semibold text-[var(--wn-ink)] truncate">
                    {item.label}
                  </div>
                  <div className="flex flex-wrap items-center gap-2 text-[11px] text-[var(--wn-ink-variant)] font-mono-num">
                    <span>
                      {item.qty} × {money(item.unitPrice)} = {money(lineTotal)}
                    </span>
                    <span
                      className={`rounded-full px-2 py-0.5 font-sans font-bold text-[10px] ${
                        item.status === 'approved'
                          ? 'bg-[#DCFCE7] text-[#15803D]'
                          : item.status === 'rejected'
                            ? 'bg-[#FEE2E2] text-[#B91C1C]'
                            : 'bg-[var(--wn-surface)] text-[var(--wn-primary)]'
                      }`}
                    >
                      {item.status === 'approved'
                        ? t('extraApproved')
                        : item.status === 'rejected'
                          ? t('extraRejected')
                          : t('extraPending')}
                    </span>
                  </div>
                </div>

                {!readOnly && item.status === 'pending' && mode === 'customer' && (
                  <div className="flex items-center gap-1.5 shrink-0">
                    <Button size="sm" onClick={() => onRespondExtra(item.id, 'approved')}>
                      <Check className="w-3.5 h-3.5" />
                      <span>{t('extraApproveBtn')}</span>
                    </Button>
                    <Button
                      size="sm"
                      variant="secondary"
                      onClick={() => onRespondExtra(item.id, 'rejected')}
                    >
                      <X className="w-3.5 h-3.5" />
                    </Button>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* Provider add-extra form */}
      {canAdd && (
        <form onSubmit={handleSubmit} className="grid grid-cols-12 gap-2 pt-1">
          <input
            type="text"
            value={label}
            onChange={(e) => setLabel(e.target.value)}
            placeholder={t('extraItemLabel')}
            className="col-span-12 sm:col-span-6 h-9 rounded-[10px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/50 px-3 text-xs text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
          <input
            type="number"
            min={1}
            value={qty}
            onChange={(e) => setQty(e.target.value)}
            placeholder={t('extraItemQty')}
            className="col-span-3 sm:col-span-2 h-9 rounded-[10px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/50 px-2.5 text-xs font-mono-num text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
          <input
            type="number"
            min={1}
            value={unitPrice}
            onChange={(e) => setUnitPrice(e.target.value)}
            placeholder={t('extraItemPrice')}
            className="col-span-5 sm:col-span-2 h-9 rounded-[10px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/50 px-2.5 text-xs font-mono-num text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
          <Button
            type="submit"
            size="sm"
            disabled={!label.trim() || !unitPrice || Number(unitPrice) <= 0}
            className="col-span-4 sm:col-span-2 h-9"
          >
            <Plus className="w-3.5 h-3.5" />
            <span className="hidden sm:inline">{t('add')}</span>
          </Button>
        </form>
      )}
    </section>
  );
}
