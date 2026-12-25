import { useMemo, useState } from 'react';
import {
  Bell,
  Briefcase,
  CheckCheck,
  CreditCard,
  MessageSquare,
  X,
} from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { AppNotification, Locale, NotificationKind } from '../types/database';

type Props = {
  locale: Locale;
  notifications: AppNotification[];
  open: boolean;
  onClose: () => void;
  onMarkAllRead: () => void;
  onSelect: (notification: AppNotification) => void;
};

type Filter = 'all' | NotificationKind;

export function NotificationCenter({
  locale,
  notifications,
  open,
  onClose,
  onMarkAllRead,
  onSelect,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [filter, setFilter] = useState<Filter>('all');

  const unreadCount = notifications.filter((n) => !n.read).length;

  const filtered = useMemo(
    () => (filter === 'all' ? notifications : notifications.filter((n) => n.kind === filter)),
    [notifications, filter],
  );

  if (!open) return null;

  const iconFor = (kind: NotificationKind) => {
    switch (kind) {
      case 'payment':
        return <CreditCard className="w-4 h-4 text-[var(--wn-success)]" />;
      case 'message':
        return <MessageSquare className="w-4 h-4 text-[var(--wn-tertiary)]" />;
      default:
        return <Briefcase className="w-4 h-4 text-[var(--wn-primary)]" />;
    }
  };

  return (
    <div
      dir={isRtl ? 'rtl' : 'ltr'}
      className="fixed inset-0 z-50 flex justify-end bg-black/40 backdrop-blur-[1px] wn-no-print"
      onClick={onClose}
    >
      <aside
        onClick={(e) => e.stopPropagation()}
        className="wn-stage-enter w-full max-w-sm bg-[var(--wn-surface)] h-full shadow-[var(--wn-shadow-lg)] border-s border-[var(--wn-outline-variant)]/40 flex flex-col"
      >
        {/* Header */}
        <div className="p-4 sm:p-5 border-b border-[var(--wn-outline-variant)]/40 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Bell className="w-5 h-5 text-[var(--wn-primary)]" />
            <h2 className="font-display text-[18px] font-bold text-[var(--wn-ink)]">
              {t('notifTitle')}
            </h2>
            {unreadCount > 0 && (
              <span className="rounded-full bg-[var(--wn-primary)] text-[var(--wn-on-primary)] px-2 py-0.5 text-[11px] font-bold tabular-nums">
                {unreadCount}
              </span>
            )}
          </div>
          <div className="flex items-center gap-1">
            {unreadCount > 0 && (
              <button
                type="button"
                onClick={onMarkAllRead}
                className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-semibold text-[var(--wn-primary)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
              >
                <CheckCheck className="w-3.5 h-3.5" />
                <span>{t('markAllRead')}</span>
              </button>
            )}
            <button
              type="button"
              onClick={onClose}
              aria-label={t('close')}
              className="w-8 h-8 rounded-full hover:bg-[var(--wn-surface-low)] inline-flex items-center justify-center text-[var(--wn-ink-variant)] cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Filter Chips */}
        <div className="px-4 py-3 border-b border-[var(--wn-outline-variant)]/30 flex gap-1.5 overflow-x-auto">
          {(
            [
              ['all', t('notifAll')],
              ['job', t('notifJobs')],
              ['payment', t('notifPayments')],
              ['message', t('notifMessages')],
            ] as Array<[Filter, string]>
          ).map(([key, label]) => (
            <button
              key={key}
              type="button"
              onClick={() => setFilter(key)}
              className={`px-3 py-1 rounded-full text-xs font-semibold whitespace-nowrap transition cursor-pointer ${
                filter === key
                  ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                  : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink-variant)] hover:bg-[var(--wn-surface-mid)]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        {/* Notifications List */}
        <div className="flex-1 overflow-y-auto divide-y divide-[var(--wn-outline-variant)]/25">
          {filtered.length === 0 ? (
            <div className="p-10 text-center text-sm text-[var(--wn-ink-variant)]">
              {t('noNotifications')}
            </div>
          ) : (
            filtered.map((n) => (
              <button
                key={n.id}
                type="button"
                onClick={() => onSelect(n)}
                className={`w-full p-4 flex items-start gap-3 text-start transition cursor-pointer hover:bg-[var(--wn-surface-low)] ${
                  !n.read ? 'bg-[var(--wn-secondary-container)]/25' : ''
                }`}
              >
                <span className="w-9 h-9 rounded-full bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/40 inline-flex items-center justify-center shrink-0 mt-0.5">
                  {iconFor(n.kind)}
                </span>
                <div className="flex-1 min-w-0 space-y-0.5">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                      {n.title}
                    </span>
                    <span className="text-[10px] text-[var(--wn-ink-subtle)] shrink-0">
                      {n.createdAt}
                    </span>
                  </div>
                  <p className="text-xs text-[var(--wn-ink-variant)] leading-relaxed">{n.body}</p>
                </div>
                {!n.read && (
                  <span className="w-2 h-2 rounded-full bg-[var(--wn-primary)] shrink-0 mt-2" />
                )}
              </button>
            ))
          )}
        </div>
      </aside>
    </div>
  );
}
