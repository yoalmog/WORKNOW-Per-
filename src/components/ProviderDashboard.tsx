import { useMemo, useState } from 'react';
import {
  Calendar,
  CheckCircle2,
  Clock,
  DollarSign,
  Download,
  Inbox,
  MapPin,
  Pencil,
  ReceiptText,
  Star,
  TrendingUp,
  XCircle,
} from 'lucide-react';
import { COPY, money } from '../data/worknowData';
import { downloadCsv } from '../lib/exportUtils';
import type { Job, Locale, PaymentRecord, Provider } from '../types/database';
import { ProviderProfileEditor } from './ProviderProfileEditor';
import { SchedulePicker } from './SchedulePicker';
import { Button, ProviderAvatar, StatusPill } from './ui';

type Props = {
  locale: Locale;
  provider: Provider;
  jobs: Job[];
  payments: PaymentRecord[];
  onToggleAvailability: () => void;
  onAcceptJob: (job: Job) => void;
  onDeclineJob: (job: Job) => void;
  onOpenJob: (jobId: string) => void;
  onOpenReceipt: (job: Job) => void;
  blockedSlots: string[];
  onToggleBlockedSlot: (slotKey: string) => void;
  onUpdateProvider: (providerId: string, patch: Partial<Provider>) => void;
};

const WEEKLY_DATA: Record<Locale, Array<{ label: string; value: number }>> = {
  es: [
    { label: 'Lun', value: 180 },
    { label: 'Mar', value: 120 },
    { label: 'Mié', value: 260 },
    { label: 'Jue', value: 150 },
    { label: 'Vie', value: 310 },
    { label: 'Sáb', value: 240 },
    { label: 'Dom', value: 90 },
  ],
  en: [
    { label: 'Mon', value: 180 },
    { label: 'Tue', value: 120 },
    { label: 'Wed', value: 260 },
    { label: 'Thu', value: 150 },
    { label: 'Fri', value: 310 },
    { label: 'Sat', value: 240 },
    { label: 'Sun', value: 90 },
  ],
  he: [
    { label: 'ב׳', value: 180 },
    { label: 'ג׳', value: 120 },
    { label: 'ד׳', value: 260 },
    { label: 'ה׳', value: 150 },
    { label: 'ו׳', value: 310 },
    { label: 'ש׳', value: 240 },
    { label: 'א׳', value: 90 },
  ],
};

const MONTHLY_DATA: Record<Locale, Array<{ label: string; value: number }>> = {
  es: [
    { label: 'Jul', value: 1920 },
    { label: 'Ago', value: 2340 },
    { label: 'Sep', value: 2110 },
    { label: 'Oct', value: 2680 },
    { label: 'Nov', value: 2950 },
    { label: 'Dic', value: 3240 },
  ],
  en: [
    { label: 'Jul', value: 1920 },
    { label: 'Aug', value: 2340 },
    { label: 'Sep', value: 2110 },
    { label: 'Oct', value: 2680 },
    { label: 'Nov', value: 2950 },
    { label: 'Dec', value: 3240 },
  ],
  he: [
    { label: 'יול', value: 1920 },
    { label: 'אוג', value: 2340 },
    { label: 'ספט', value: 2110 },
    { label: 'אוק', value: 2680 },
    { label: 'נוב', value: 2950 },
    { label: 'דצמ', value: 3240 },
  ],
};

export function ProviderDashboard({
  locale,
  provider,
  jobs,
  payments,
  onToggleAvailability,
  onAcceptJob,
  onDeclineJob,
  onOpenJob,
  onOpenReceipt,
  blockedSlots,
  onToggleBlockedSlot,
  onUpdateProvider,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const [chartMode, setChartMode] = useState<'weekly' | 'monthly'>('monthly');
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null);
  const [editorOpen, setEditorOpen] = useState(false);

  const incomingRequests = useMemo(
    () =>
      jobs.filter(
        (j) =>
          j.status === 'searching' ||
          (j.status === 'candidate_pending' && j.isDirectHire && j.activeProvider?.id === provider.id),
      ),
    [jobs, provider.id],
  );

  const activeJobs = useMemo(
    () =>
      jobs.filter(
        (j) =>
          ['confirmed', 'en_route', 'arrived', 'in_progress', 'awaiting_customer_approval'].includes(
            j.status,
          ),
      ),
    [jobs],
  );

  const recordedNetTotal = useMemo(
    () => payments.reduce((sum, p) => sum + (p.grossAmount - p.platformFee), 0),
    [payments],
  );

  const pendingAmount = useMemo(
    () =>
      jobs
        .filter((j) => j.status === 'completed' && !j.paymentRecorded)
        .reduce((sum, j) => sum + j.price * 0.9, 0),
    [jobs],
  );

  const series = useMemo(() => {
    const base = chartMode === 'weekly' ? WEEKLY_DATA[locale] : MONTHLY_DATA[locale];
    return base.map((point, idx) =>
      idx === base.length - 1
        ? { ...point, value: point.value + Math.round(recordedNetTotal) }
        : point,
    );
  }, [chartMode, locale, recordedNetTotal]);

  const maxVal = Math.max(...series.map((d) => d.value), 1);

  return (
    <div className="space-y-6">
      {/* Provider Identity + Availability Switch Header */}
      <section className="rounded-[24px] bg-[var(--wn-primary-container)] text-white p-5 sm:p-6 shadow-[var(--wn-shadow-md)] space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3.5 min-w-0">
            <ProviderAvatar
              provider={provider}
              size={60}
              showVerified
              ringClass="ring-2 ring-white/80"
            />
            <div className="min-w-0">
              <div className="text-xs font-semibold text-[#FFEDD5] uppercase tracking-wide">
                {t('proDashboardTitle')}
              </div>
              <h1 className="font-display text-[22px] sm:text-[26px] font-bold truncate">
                {provider.name}
              </h1>
              <p className="text-xs text-[#FFEDD5] truncate">
                {provider.trade} • {provider.district}
              </p>
            </div>
          </div>

          <button
            type="button"
            role="switch"
            aria-checked={provider.acceptingJobs}
            onClick={onToggleAvailability}
            className="inline-flex items-center gap-3 rounded-full bg-white/15 hover:bg-white/25 px-4 py-2 transition cursor-pointer"
          >
            <span className="relative flex h-2.5 w-2.5">
              {provider.acceptingJobs && (
                <span className="wn-dot-ping absolute inline-flex h-full w-full rounded-full bg-[#4ADE80]" />
              )}
              <span
                className={`relative inline-flex rounded-full h-2.5 w-2.5 ${
                  provider.acceptingJobs ? 'bg-[#4ADE80]' : 'bg-[#CBD5E1]'
                }`}
              />
            </span>
            <span className="text-xs font-bold">
              {provider.acceptingJobs ? t('onlineStatus') : t('offlineStatus')}
            </span>
            <span
              className={`w-10 h-6 rounded-full p-0.5 flex transition ${
                provider.acceptingJobs ? 'bg-[#15803D] justify-end' : 'bg-white/30 justify-start'
              }`}
            >
              <span className="w-5 h-5 rounded-full bg-white shadow-sm" />
            </span>
          </button>
        </div>

        <div className="pt-1 flex justify-start">
          <button
            type="button"
            onClick={() => setEditorOpen(true)}
            className="inline-flex items-center gap-2 rounded-full bg-white/15 hover:bg-white/25 px-4 py-1.5 text-xs font-semibold text-white transition cursor-pointer"
          >
            <Pencil className="w-3.5 h-3.5" />
            <span>{t('editProfileBtn')}</span>
          </button>
        </div>
      </section>

      {/* KPI Row */}
      <section className="grid grid-cols-2 lg:grid-cols-4 gap-3.5">
        <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1">
          <div className="flex items-center justify-between text-xs text-[var(--wn-ink-variant)]">
            <span>{t('monthlyEarnings')}</span>
            <DollarSign className="w-4 h-4 text-[var(--wn-primary)]" />
          </div>
          <div className="font-display text-[26px] font-bold text-[var(--wn-ink)] tabular-nums">
            {money(3240 + recordedNetTotal)}
          </div>
          <div className="text-[11px] font-semibold text-[var(--wn-success)]">+14%</div>
        </article>

        <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1">
          <div className="flex items-center justify-between text-xs text-[var(--wn-ink-variant)]">
            <span>{t('completedJobs')}</span>
            <CheckCircle2 className="w-4 h-4 text-[var(--wn-success)]" />
          </div>
          <div className="font-display text-[26px] font-bold text-[var(--wn-ink)] tabular-nums">
            {provider.jobs + jobs.filter((j) => j.status === 'completed').length}
          </div>
          <div className="text-[11px] text-[var(--wn-ink-variant)]">{provider.satisfaction}% OK</div>
        </article>

        <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1">
          <div className="flex items-center justify-between text-xs text-[var(--wn-ink-variant)]">
            <span>{t('pendingPayouts')}</span>
            <Clock className="w-4 h-4 text-[var(--wn-tertiary)]" />
          </div>
          <div className="font-display text-[26px] font-bold text-[var(--wn-tertiary)] tabular-nums">
            {money(pendingAmount)}
          </div>
          <div className="text-[11px] text-[var(--wn-ink-variant)]">{t('netEarnings')}</div>
        </article>

        <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1">
          <div className="flex items-center justify-between text-xs text-[var(--wn-ink-variant)]">
            <span>{t('reviews')}</span>
            <Star className="w-4 h-4 fill-[#F59E0B] text-[#F59E0B]" />
          </div>
          <div className="font-display text-[26px] font-bold text-[var(--wn-ink)] tabular-nums">
            {provider.rating.toFixed(1)}
          </div>
          <div className="text-[11px] text-[var(--wn-ink-variant)] tabular-nums">
            ({provider.reviewCount})
          </div>
        </article>
      </section>

      {/* Incoming Requests Inbox */}
      <section className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-4">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Inbox className="w-5 h-5 text-[var(--wn-primary)]" />
            <h2 className="font-display text-[18px] font-semibold text-[var(--wn-ink)]">
              {t('incomingRequests')}
            </h2>
          </div>
          {incomingRequests.length > 0 && (
            <span className="rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] px-2.5 py-0.5 text-xs font-bold tabular-nums">
              {incomingRequests.length}
            </span>
          )}
        </div>

        {incomingRequests.length === 0 ? (
          <p className="text-sm text-[var(--wn-ink-variant)] py-4 text-center">{t('noIncoming')}</p>
        ) : (
          <div className="grid gap-3 md:grid-cols-2">
            {incomingRequests.map((job) => (
              <article
                key={job.id}
                className={`rounded-[16px] p-4 border space-y-3 transition ${
                  job.isDirectHire
                    ? 'border-[var(--wn-primary)]/50 bg-[var(--wn-secondary-container)]/30'
                    : 'border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface-low)]'
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="space-y-1 min-w-0">
                    <div className="flex flex-wrap items-center gap-1.5">
                      {job.isDirectHire && (
                        <span className="rounded-full bg-[var(--wn-primary)] text-[var(--wn-on-primary)] px-2 py-0.5 text-[10px] font-bold">
                          {t('directHireBadge')}
                        </span>
                      )}
                      {job.isUrgent && (
                        <span className="rounded-full bg-[var(--wn-tertiary-container)]/15 text-[var(--wn-tertiary)] px-2 py-0.5 text-[10px] font-bold">
                          {t('urgentBadge')}
                        </span>
                      )}
                    </div>
                    <h3 className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                      {job.title}
                    </h3>
                    <p className="text-xs text-[var(--wn-ink-variant)] line-clamp-2">
                      {job.description}
                    </p>
                  </div>
                  <div className="font-mono-num text-lg font-bold text-[var(--wn-primary)] shrink-0">
                    {money(job.price)}
                  </div>
                </div>

                <div className="flex items-center justify-between text-[11px] text-[var(--wn-ink-variant)]">
                  <span className="inline-flex items-center gap-1">
                    <MapPin className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
                    {job.district}
                  </span>
                  <span className="font-semibold uppercase">{job.paymentMethod}</span>
                </div>

                <div className="flex gap-2">
                  <Button
                    size="sm"
                    className="flex-1"
                    disabled={!provider.acceptingJobs}
                    onClick={() => onAcceptJob(job)}
                  >
                    <CheckCircle2 className="w-4 h-4" />
                    <span>{t('acceptRequest')}</span>
                  </Button>
                  <Button
                    size="sm"
                    variant="secondary"
                    onClick={() => onDeclineJob(job)}
                  >
                    <XCircle className="w-4 h-4" />
                    <span>{t('declineRequest')}</span>
                  </Button>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      {/* Active Assigned Jobs */}
      {activeJobs.length > 0 && (
        <section className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-3">
          <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
            {t('tabActive')} ({activeJobs.length})
          </h2>
          <div className="space-y-2.5">
            {activeJobs.map((job) => (
              <button
                key={job.id}
                type="button"
                onClick={() => onOpenJob(job.id)}
                className="w-full rounded-[14px] bg-[var(--wn-surface-low)] hover:bg-[var(--wn-surface-mid)] p-3.5 flex items-center justify-between gap-3 text-start transition cursor-pointer"
              >
                <div className="min-w-0 space-y-1">
                  <StatusPill status={job.status} locale={locale} />
                  <div className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                    {job.title}
                  </div>
                </div>
                <span className="font-mono-num font-bold text-sm text-[var(--wn-primary)] shrink-0">
                  {money(job.price)}
                </span>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Interactive Provider Availability Calendar */}
      <section className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-4">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Calendar className="w-5 h-5 text-[var(--wn-primary)]" />
            <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
              {t('availabilityCalTitle')}
            </h2>
          </div>
          {blockedSlots.length > 0 && (
            <span className="rounded-full bg-[var(--wn-error)]/12 text-[var(--wn-error)] px-2.5 py-0.5 text-[11px] font-bold tabular-nums">
              {blockedSlots.length} {t('slotBlocked')}
            </span>
          )}
        </div>
        <SchedulePicker
          mode="availability"
          locale={locale}
          blockedSlots={blockedSlots}
          onToggleBlocked={onToggleBlockedSlot}
        />
      </section>

      {/* Earnings Bar Chart + Payout Ledger */}
      <div className="grid gap-4 lg:grid-cols-2">
        <section className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-4">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <TrendingUp className="w-5 h-5 text-[var(--wn-primary)]" />
              <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
                {t('earningsChartTitle')}
              </h2>
            </div>
            <div className="inline-flex rounded-full bg-[var(--wn-surface-low)] p-0.5">
              {(['weekly', 'monthly'] as const).map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setChartMode(m)}
                  className={`px-3 py-1 rounded-full text-[11px] font-semibold transition cursor-pointer ${
                    chartMode === m
                      ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                      : 'text-[var(--wn-ink-variant)]'
                  }`}
                >
                  {m === 'weekly' ? t('chartWeekly') : t('chartMonthly')}
                </button>
              ))}
            </div>
          </div>

          <div className="h-44 flex items-end justify-between gap-2 pt-4 px-1">
            {series.map((bar, idx) => {
              const heightPct = Math.max(12, Math.round((bar.value / maxVal) * 100));
              const isHighlighted = hoveredIdx === idx || idx === series.length - 1;
              return (
                <div
                  key={bar.label}
                  className="flex-1 flex flex-col items-center gap-1.5 h-full justify-end"
                  onMouseEnter={() => setHoveredIdx(idx)}
                  onMouseLeave={() => setHoveredIdx(null)}
                >
                  <span
                    className={`font-mono-num text-[10px] font-semibold transition-opacity ${
                      isHighlighted ? 'opacity-100 text-[var(--wn-primary)]' : 'opacity-60 text-[var(--wn-ink-variant)]'
                    }`}
                  >
                    {bar.value}
                  </span>
                  <div
                    className={`w-full max-w-[36px] rounded-t-[10px] transition-all duration-500 ease-out ${
                      idx === series.length - 1
                        ? 'bg-[var(--wn-primary)]'
                        : isHighlighted
                          ? 'bg-[var(--wn-primary-container)]'
                          : 'bg-[var(--wn-secondary-container)]'
                    }`}
                    style={{ height: `${heightPct}%` }}
                  />
                  <span className="text-[11px] font-semibold text-[var(--wn-ink-variant)]">
                    {bar.label}
                  </span>
                </div>
              );
            })}
          </div>
        </section>

        <section className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-3">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
              {t('payoutLedger')}
            </h2>
            <Button
              size="sm"
              variant="soft"
              onClick={() =>
                downloadCsv(
                  'worknow-payouts.csv',
                  [
                    'Job ID',
                    'Job Title',
                    'Method',
                    'Status',
                    'Gross (S/)',
                    'Fee (S/)',
                    'Net (S/)',
                    'Reference',
                    'Date',
                  ],
                  payments.map((pay) => [
                    pay.jobId,
                    pay.jobTitle,
                    pay.method.toUpperCase(),
                    pay.status,
                    pay.grossAmount.toFixed(2),
                    pay.platformFee.toFixed(2),
                    (pay.grossAmount - pay.platformFee).toFixed(2),
                    pay.referenceCode ?? '',
                    pay.createdAt,
                  ]),
                )
              }
            >
              <Download className="w-3.5 h-3.5" />
              {t('exportCsv')}
            </Button>
          </div>
          <div className="divide-y divide-[var(--wn-outline-variant)]/30">
            {payments.map((pay) => {
              const net = pay.grossAmount - pay.platformFee;
              const matchedJob = jobs.find((j) => j.id === pay.jobId);
              return (
                <div
                  key={pay.id}
                  className="py-3 first:pt-0 last:pb-0 flex items-center justify-between gap-3"
                >
                  <div className="min-w-0">
                    <div className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                      {pay.jobTitle}
                    </div>
                    <div className="font-mono-num text-[11px] text-[var(--wn-ink-variant)]">
                      {pay.jobId} • {pay.method.toUpperCase()}
                      {pay.referenceCode ? ` • ${pay.referenceCode}` : ''}
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    <div className="text-end">
                      <div className="font-mono-num text-sm font-bold text-[var(--wn-success)]">
                        +S/ {net.toFixed(0)}
                      </div>
                      <div className="font-mono-num text-[10px] text-[var(--wn-ink-subtle)]">
                        -{pay.platformFee.toFixed(0)} fee
                      </div>
                    </div>
                    {matchedJob && (
                      <button
                        type="button"
                        onClick={() => onOpenReceipt(matchedJob)}
                        aria-label={t('viewReceipt')}
                        className="w-8 h-8 rounded-full bg-[var(--wn-surface-low)] hover:bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center cursor-pointer"
                      >
                        <ReceiptText className="w-4 h-4" />
                      </button>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      </div>

      {editorOpen && (
        <ProviderProfileEditor
          locale={locale}
          provider={provider}
          onSave={(patch) => onUpdateProvider(provider.id, patch)}
          onClose={() => setEditorOpen(false)}
        />
      )}
    </div>
  );
}
