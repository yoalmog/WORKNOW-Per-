import { CheckCircle2, Clock, CreditCard, Gavel, History, PackagePlus, PenTool, ShieldCheck, Star } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Job, JobActivityEvent, Locale } from '../types/database';

type Props = {
  job: Job;
  locale: Locale;
};

function deriveFallbackEvents(job: Job, t: (k: string) => string): JobActivityEvent[] {
  const list: JobActivityEvent[] = [
    { id: 'ev-created', label: t('timelineCreated'), timestamp: job.createdAt, kind: 'created' },
  ];
  if (job.activeProvider) {
    list.push({
      id: 'ev-pro',
      label: `${t('timelineAccepted')} — ${job.activeProvider.name}`,
      timestamp: job.createdAt,
      kind: 'status',
    });
  }
  if (job.pinVerified) {
    list.push({
      id: 'ev-pin',
      label: t('timelinePinVerified'),
      timestamp: job.createdAt,
      kind: 'pin',
    });
  }
  if (job.paymentRecorded) {
    list.push({
      id: 'ev-pay',
      label: `${t('timelinePaid')} (${job.paymentMethod.toUpperCase()})`,
      timestamp: job.createdAt,
      kind: 'payment',
    });
  }
  if (job.status === 'completed') {
    list.push({
      id: 'ev-done',
      label: t('timelineCompleted'),
      timestamp: job.createdAt,
      kind: 'status',
    });
  }
  return list;
}

export function JobTimelineCard({ job, locale }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const events =
    job.activityLog && job.activityLog.length > 0
      ? job.activityLog
      : deriveFallbackEvents(job, t);

  const iconFor = (kind: JobActivityEvent['kind']) => {
    switch (kind) {
      case 'pin':
        return <ShieldCheck className="w-3.5 h-3.5 text-[#15803D]" />;
      case 'payment':
        return <CreditCard className="w-3.5 h-3.5 text-[var(--wn-primary)]" />;
      case 'extra':
        return <PackagePlus className="w-3.5 h-3.5 text-[var(--wn-tertiary)]" />;
      case 'rating':
        return <Star className="w-3.5 h-3.5 text-[#F59E0B]" />;
      case 'quote':
        return <Gavel className="w-3.5 h-3.5 text-[var(--wn-primary)]" />;
      case 'signature':
        return <PenTool className="w-3.5 h-3.5 text-[#15803D]" />;
      case 'status':
        return <CheckCircle2 className="w-3.5 h-3.5 text-[var(--wn-primary)]" />;
      default:
        return <Clock className="w-3.5 h-3.5 text-[var(--wn-ink-variant)]" />;
    }
  };

  return (
    <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 sm:p-5 shadow-[var(--wn-shadow-sm)] space-y-3.5">
      <div className="flex items-center gap-2">
        <History className="w-4 h-4 text-[var(--wn-primary)]" />
        <h3 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
          {t('timelineTitle')}
        </h3>
      </div>

      <ol className="relative border-s-2 border-[var(--wn-outline-variant)]/40 ms-3 space-y-3.5">
        {events.map((ev) => (
          <li key={ev.id} className="ms-5 relative">
            <span className="absolute -start-[29px] top-0.5 w-6 h-6 rounded-full bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 flex items-center justify-center">
              {iconFor(ev.kind)}
            </span>
            <div className="flex items-baseline justify-between gap-2">
              <span className="text-xs font-semibold text-[var(--wn-ink)]">{ev.label}</span>
              <span className="font-mono-num text-[10px] text-[var(--wn-ink-subtle)] shrink-0">
                {ev.timestamp}
              </span>
            </div>
          </li>
        ))}
      </ol>
    </section>
  );
}
