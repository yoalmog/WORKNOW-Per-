import { useState } from 'react';
import { CheckCircle2, Circle, ClipboardCheck, Plus } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Job, Locale, Mode } from '../types/database';
import { PhotoPicker } from './PhotoPicker';

type Props = {
  job: Job;
  mode: Mode;
  locale: Locale;
  readOnly?: boolean;
  onToggleItem: (itemId: string) => void;
  onAddItem: (label: string) => void;
  onChangeProofPhotos: (photos: string[]) => void;
};

export function JobChecklistCard({
  job,
  mode,
  locale,
  readOnly = false,
  onToggleItem,
  onAddItem,
  onChangeProofPhotos,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const [newTask, setNewTask] = useState('');

  const items = job.checklist ?? [];
  const photos = job.completionPhotos ?? [];
  const doneCount = items.filter((i) => i.done).length;
  const pct = items.length > 0 ? Math.round((doneCount / items.length) * 100) : 0;
  const canEdit = !readOnly && (mode === 'provider' || job.status !== 'completed');

  const handleAdd = (e: React.FormEvent) => {
    e.preventDefault();
    const label = newTask.trim();
    if (!label) return;
    onAddItem(label);
    setNewTask('');
  };

  return (
    <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 sm:p-5 shadow-[var(--wn-shadow-sm)] space-y-4">
      <div className="flex items-start justify-between gap-3">
        <div className="space-y-0.5 min-w-0">
          <div className="flex items-center gap-2">
            <ClipboardCheck className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
            <h3 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
              {t('checklistTitle')}
            </h3>
          </div>
          <p className="text-xs text-[var(--wn-ink-variant)]">{t('checklistSub')}</p>
        </div>
        <span
          className={`rounded-full px-2.5 py-0.5 text-[11px] font-mono-num font-bold shrink-0 ${
            pct === 100 && items.length > 0
              ? 'bg-[#DCFCE7] text-[#15803D]'
              : 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)]'
          }`}
        >
          {doneCount}/{items.length}
        </span>
      </div>

      {/* Progress Bar */}
      {items.length > 0 && (
        <div className="h-1.5 rounded-full bg-[var(--wn-surface-mid)] overflow-hidden">
          <div
            className={`h-full rounded-full transition-all duration-500 ease-out ${
              pct === 100 ? 'bg-[var(--wn-success)]' : 'bg-[var(--wn-primary)]'
            }`}
            style={{ width: `${pct}%` }}
          />
        </div>
      )}

      {/* Checklist items */}
      <div className="space-y-2">
        {items.map((item) => (
          <button
            key={item.id}
            type="button"
            disabled={!canEdit}
            onClick={() => onToggleItem(item.id)}
            className={`w-full rounded-[12px] px-3.5 py-2.5 flex items-center gap-3 text-start border transition ${
              item.done
                ? 'bg-[#DCFCE7]/45 dark:bg-[#15803D]/15 border-[#15803D]/25 text-[var(--wn-ink)]'
                : 'bg-[var(--wn-surface-low)] border-[var(--wn-outline-variant)]/35 text-[var(--wn-ink)]'
            } ${canEdit ? 'hover:border-[var(--wn-primary)]/45 cursor-pointer' : 'cursor-default'}`}
          >
            {item.done ? (
              <CheckCircle2 className="w-4 h-4 text-[var(--wn-success)] shrink-0" />
            ) : (
              <Circle className="w-4 h-4 text-[var(--wn-ink-subtle)] shrink-0" />
            )}
            <span className={`text-sm flex-1 ${item.done ? 'line-through opacity-75' : 'font-medium'}`}>
              {item.label}
            </span>
          </button>
        ))}
      </div>

      {/* Add custom task */}
      {canEdit && (
        <form onSubmit={handleAdd} className="flex items-center gap-2">
          <input
            type="text"
            value={newTask}
            onChange={(e) => setNewTask(e.target.value)}
            placeholder={t('checklistAddPlaceholder')}
            className="flex-1 h-9 rounded-full bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/50 px-3.5 text-xs text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
          <button
            type="submit"
            disabled={!newTask.trim()}
            aria-label={t('add')}
            className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center disabled:opacity-45 cursor-pointer shrink-0"
          >
            <Plus className="w-4 h-4" />
          </button>
        </form>
      )}

      {/* Completion proof photos */}
      {canEdit ? (
        <PhotoPicker
          locale={locale}
          photos={photos}
          onChange={onChangeProofPhotos}
          label={t('checklistProofPhotos')}
          maxCount={4}
        />
      ) : (
        photos.length > 0 && (
          <div className="space-y-2 pt-1">
            <div className="text-xs font-semibold text-[var(--wn-ink-variant)]">
              {t('checklistProofPhotos')}
            </div>
            <div className="grid grid-cols-4 gap-2">
              {photos.map((url, idx) => (
                <div
                  key={`proof-${idx}`}
                  className="aspect-square rounded-[10px] overflow-hidden border border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface-mid)]"
                >
                  <img src={url} alt="" className="w-full h-full object-cover" />
                </div>
              ))}
            </div>
          </div>
        )
      )}
    </section>
  );
}
