import React, { useEffect, useRef, useState } from 'react';
import {
  BadgeCheck,
  Hammer,
  Heart,
  Leaf,
  Loader2,
  Paintbrush,
  Star,
  Wrench,
  Zap,
  HardHat,
} from 'lucide-react';
import type { CategoryKey, JobStatus, Locale, Provider } from '../types/database';
import { COPY } from '../data/worknowData';

export function WorknowLogo({ compact = false }: { compact?: boolean }) {
  return (
    <div className="inline-flex items-center gap-2.5 select-none">
      <svg
        width={compact ? 32 : 38}
        height={compact ? 32 : 38}
        viewBox="0 0 48 48"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
        className="shrink-0"
      >
        <path
          d="M6 22L24 8L42 22"
          stroke="var(--wn-primary)"
          strokeWidth="3.8"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M11 20V37C11 38.6569 12.3431 40 14 40H34C35.6569 40 37 38.6569 37 37V20"
          stroke="var(--wn-primary-container)"
          strokeWidth="3.4"
          strokeLinecap="round"
        />
        <path
          d="M19 32L29 22M26 20L30 24"
          stroke="var(--wn-primary)"
          strokeWidth="3.2"
          strokeLinecap="round"
        />
        <path
          d="M18 22L28 32"
          stroke="var(--wn-primary-container)"
          strokeWidth="3.2"
          strokeLinecap="round"
        />
      </svg>
      <div className="leading-none">
        <div className="font-display text-[17px] font-bold tracking-tight text-[var(--wn-ink)]">
          WORK<span className="text-[var(--wn-primary)]">NOW</span>
        </div>
        <div className="text-[11px] font-semibold text-[var(--wn-ink-variant)] tracking-wide">
          Perú
        </div>
      </div>
    </div>
  );
}

export function CategoryIcon({
  categoryKey,
  className = 'w-5 h-5',
}: {
  categoryKey: CategoryKey;
  className?: string;
}) {
  switch (categoryKey) {
    case 'electricity':
      return <Zap className={className} strokeWidth={2} />;
    case 'plumbing':
      return <Wrench className={className} strokeWidth={2} />;
    case 'repairs':
      return <Hammer className={className} strokeWidth={2} />;
    case 'painting':
      return <Paintbrush className={className} strokeWidth={2} />;
    case 'cleaning':
      return <HardHat className={className} strokeWidth={2} />;
    case 'gardening':
      return <Leaf className={className} strokeWidth={2} />;
  }
}

export function Button({
  children,
  variant = 'primary',
  size = 'md',
  loading = false,
  loadingText,
  disabled,
  className = '',
  ...props
}: React.ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary' | 'danger' | 'ghost' | 'soft';
  size?: 'sm' | 'md' | 'lg';
  loading?: boolean;
  loadingText?: React.ReactNode;
}) {
  const sizeClass =
    size === 'sm'
      ? 'min-h-[36px] px-4 text-xs'
      : size === 'lg'
        ? 'min-h-[50px] px-6 text-[15px]'
        : 'min-h-[44px] px-5 text-sm';

  const variantClass = {
    primary:
      'bg-[var(--wn-primary)] text-[var(--wn-on-primary)] hover:bg-[var(--wn-primary-container)] border border-transparent shadow-[var(--wn-shadow-sm)]',
    soft:
      'bg-[var(--wn-secondary-container)] text-[var(--wn-on-secondary-container)] hover:opacity-90 border border-transparent',
    secondary:
      'bg-[var(--wn-surface)] text-[var(--wn-ink)] border border-[var(--wn-outline-variant)] hover:bg-[var(--wn-surface-low)]',
    danger:
      'bg-[var(--wn-error)] text-[var(--wn-on-error)] hover:opacity-90 border border-transparent',
    ghost:
      'bg-transparent text-[var(--wn-ink-variant)] border border-transparent hover:bg-[var(--wn-surface-low)] hover:text-[var(--wn-ink)]',
  }[variant];

  return (
    <button
      {...props}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      className={`inline-flex items-center justify-center gap-2 rounded-full font-semibold transition duration-150 ease-out active:scale-[0.98] cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[var(--wn-primary)] ${sizeClass} ${variantClass} ${className}`}
    >
      {loading && <Loader2 className="w-4 h-4 animate-spin shrink-0" aria-hidden="true" />}
      {loading ? (loadingText ?? children) : children}
    </button>
  );
}

export function ProviderAvatar({
  provider,
  size = 56,
  showVerified = false,
  ringClass = 'ring-2 ring-[var(--wn-surface-low)]',
}: {
  provider: Pick<Provider, 'initials' | 'tint' | 'avatarUrl' | 'name' | 'verified'>;
  size?: number;
  showVerified?: boolean;
  ringClass?: string;
}) {
  const [imgFailed, setImgFailed] = useState(false);

  return (
    <div className="relative shrink-0" style={{ width: size, height: size }}>
      {provider.avatarUrl && !imgFailed ? (
        <img
          src={provider.avatarUrl}
          alt={provider.name}
          onError={() => setImgFailed(true)}
          className={`w-full h-full rounded-full object-cover ${ringClass}`}
        />
      ) : (
        <div
          className={`w-full h-full rounded-full inline-flex items-center justify-center font-display font-bold text-[#431407] ${ringClass}`}
          style={{
            backgroundColor: provider.tint,
            fontSize: Math.round(size * 0.34),
          }}
        >
          {provider.initials}
        </div>
      )}
      {showVerified && provider.verified && (
        <span
          className="absolute bottom-0 right-0 flex h-5 w-5 items-center justify-center rounded-full bg-[var(--wn-success)] text-white ring-2 ring-[var(--wn-primary-container)]"
          title="Profesional Verificado"
        >
          <BadgeCheck className="w-3.5 h-3.5" strokeWidth={2.3} />
        </span>
      )}
    </div>
  );
}

export function AvailableBadge({ label }: { label: string }) {
  return (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-2.5 py-0.5 text-[11px] font-semibold shrink-0">
      <span className="w-1.5 h-1.5 rounded-full bg-[var(--wn-success)]" aria-hidden="true" />
      <span>{label}</span>
    </span>
  );
}

export function FavoriteButton({
  active,
  onClick,
  label,
}: {
  active: boolean;
  onClick: (e: React.MouseEvent) => void;
  label: string;
}) {
  return (
    <button
      type="button"
      aria-label={label}
      aria-pressed={active}
      onClick={onClick}
      className={`inline-flex h-9 w-9 items-center justify-center rounded-full transition cursor-pointer shrink-0 hover:bg-[var(--wn-surface-low)] ${
        active ? 'text-[var(--wn-primary)]' : 'text-[var(--wn-ink-variant)]'
      }`}
    >
      <Heart
        className="w-[19px] h-[19px]"
        strokeWidth={1.9}
        fill={active ? 'currentColor' : 'none'}
      />
    </button>
  );
}

export function RatingInline({
  rating,
  count,
  reviewsLabel,
}: {
  rating: number;
  count?: number;
  reviewsLabel?: string;
}) {
  return (
    <span className="inline-flex items-center gap-1 text-xs tabular-nums">
      <Star className="w-4 h-4 fill-[#F59E0B] text-[#F59E0B]" />
      <span className="font-semibold text-[var(--wn-ink)]">{rating.toFixed(1)}</span>
      {count !== undefined && (
        <span className="text-[var(--wn-ink-variant)]">
          ({count} {reviewsLabel ?? ''})
        </span>
      )}
    </span>
  );
}

export function statusLabelFor(status: JobStatus, locale: Locale): string {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  switch (status) {
    case 'searching':
    case 'published':
      return t('statusSearch');
    case 'candidate_pending':
      return t('statusPending');
    case 'confirmed':
      return t('statusConfirmed');
    case 'en_route':
      return t('statusEnRoute');
    case 'arrived':
      return t('statusArrived');
    case 'in_progress':
      return t('statusInProgress');
    case 'awaiting_customer_approval':
      return t('statusAwaiting');
    case 'completed':
      return t('statusCompleted');
    case 'cancelled':
      return t('statusCancelled');
    default:
      return status;
  }
}

const LIVE_PULSE_STATUSES: JobStatus[] = [
  'searching',
  'published',
  'candidate_pending',
  'confirmed',
  'en_route',
  'arrived',
  'in_progress',
  'awaiting_customer_approval',
];

const WARM_STATUSES: JobStatus[] = ['candidate_pending', 'awaiting_customer_approval'];

export function StatusPill({
  status,
  locale,
  pulseLive = true,
}: {
  status: JobStatus;
  locale: Locale;
  pulseLive?: boolean;
}) {
  const prevStatusRef = useRef<JobStatus>(status);
  const [burstKey, setBurstKey] = useState(0);

  useEffect(() => {
    if (prevStatusRef.current !== status) {
      prevStatusRef.current = status;
      setBurstKey((k) => k + 1);
    }
  }, [status]);

  const isLive = LIVE_PULSE_STATUSES.includes(status);
  const isWarm = WARM_STATUSES.includes(status);
  const isCompleted = status === 'completed';

  const style = isCompleted
    ? 'bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)]'
    : status === 'cancelled'
      ? 'bg-[var(--wn-error-container)] text-[var(--wn-on-error-container)]'
      : isWarm
        ? 'bg-[var(--wn-tertiary-container)]/15 text-[var(--wn-tertiary)]'
        : 'bg-[var(--wn-secondary-container)] text-[var(--wn-on-secondary-container)]';

  const dotColor = isCompleted
    ? 'bg-[var(--wn-success)]'
    : status === 'cancelled'
      ? 'bg-[var(--wn-error)]'
      : isWarm
        ? 'bg-[var(--wn-tertiary)]'
        : 'bg-[var(--wn-primary)]';

  const animClass =
    burstKey > 0
      ? isCompleted
        ? 'wn-status-changed-success'
        : isWarm
          ? 'wn-status-changed-warm'
          : 'wn-status-changed'
      : pulseLive && isLive
        ? isWarm
          ? 'wn-badge-live-warm'
          : 'wn-badge-live'
        : '';

  return (
    <span
      key={burstKey}
      className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-semibold transition-all duration-300 ease-out ${style} ${animClass}`}
    >
      {isLive && (
        <span className="relative flex h-2 w-2 shrink-0" aria-hidden="true">
          <span
            className={`wn-dot-ping absolute inline-flex h-full w-full rounded-full ${dotColor}`}
          />
          <span className={`relative inline-flex rounded-full h-2 w-2 ${dotColor}`} />
        </span>
      )}
      <span>{statusLabelFor(status, locale)}</span>
    </span>
  );
}
