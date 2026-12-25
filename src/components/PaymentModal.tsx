import { useEffect, useMemo, useRef, useState } from 'react';
import { Check, Copy, ShieldCheck, X } from 'lucide-react';
import { COPY, money } from '../data/worknowData';
import type { Job, Locale, PaymentMethod } from '../types/database';
import { Button } from './ui';

type Props = {
  locale: Locale;
  job: Job;
  initialMethod?: 'yape' | 'plin';
  onClose: () => void;
  onConfirm: (method: PaymentMethod, referenceCode: string) => void;
};

/** Generates a crisp deterministic 15x15 QR-like SVG matrix from a seed string */
function DeterministicQr({ seed, color }: { seed: string; color: string }) {
  const cells = useMemo(() => {
    const size = 15;
    let hash = 2166136261;
    for (let i = 0; i < seed.length; i += 1) {
      hash ^= seed.charCodeAt(i);
      hash = Math.imul(hash, 16777619);
    }

    const grid: boolean[][] = Array.from({ length: size }, () => Array(size).fill(false));

    const drawFinder = (r0: number, c0: number) => {
      for (let r = 0; r < 5; r += 1) {
        for (let c = 0; c < 5; c += 1) {
          const isBorder = r === 0 || r === 4 || c === 0 || c === 4;
          const isCenter = r === 2 && c === 2;
          grid[r0 + r][c0 + c] = isBorder || isCenter;
        }
      }
    };

    drawFinder(0, 0);
    drawFinder(0, size - 5);
    drawFinder(size - 5, 0);

    let state = hash >>> 0;
    for (let r = 0; r < size; r += 1) {
      for (let c = 0; c < size; c += 1) {
        const inFinder =
          (r < 6 && c < 6) ||
          (r < 6 && c >= size - 6) ||
          (r >= size - 6 && c < 6);
        if (inFinder) continue;
        state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
        grid[r][c] = (state & 3) !== 0 && (state & 1) === 1;
      }
    }

    return grid;
  }, [seed]);

  return (
    <svg
      viewBox="0 0 15 15"
      className="w-40 h-40 mx-auto rounded-[12px] bg-white p-2.5 border border-[var(--wn-outline-variant)]/40 shadow-sm"
      role="img"
      aria-label="QR Code"
    >
      {cells.map((row, r) =>
        row.map((on, c) =>
          on ? (
            <rect
              key={`${r}-${c}`}
              x={c + 0.08}
              y={r + 0.08}
              width={0.84}
              height={0.84}
              rx={0.18}
              fill={color}
            />
          ) : null,
        ),
      )}
    </svg>
  );
}

export function PaymentModal({
  locale,
  job,
  initialMethod = 'yape',
  onClose,
  onConfirm,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [method, setMethod] = useState<'yape' | 'plin'>(initialMethod);
  const [opCode, setOpCode] = useState('');
  const [copied, setCopied] = useState(false);
  const [isProcessing, setIsProcessing] = useState(false);
  const timerRef = useRef<number | null>(null);

  useEffect(() => {
    return () => {
      if (timerRef.current !== null) window.clearTimeout(timerRef.current);
    };
  }, []);

  const isYape = method === 'yape';
  const brandColor = isYape ? '#742384' : '#008C9E';
  const phone = isYape ? '984 512 309' : '984 778 214';
  const fee = Number((job.price * 0.1).toFixed(2));
  const net = Number((job.price - fee).toFixed(2));

  const handleCopy = () => {
    navigator.clipboard?.writeText(phone.replace(/\s+/g, '')).catch(() => undefined);
    setCopied(true);
    window.setTimeout(() => setCopied(false), 1800);
  };

  const handleConfirm = (e: React.FormEvent) => {
    e.preventDefault();
    if (isProcessing) return;
    setIsProcessing(true);
    const prefix = isYape ? 'YP' : 'PL';
    const ref =
      opCode.trim() || `${prefix}-${Math.floor(100000 + Math.random() * 899999)}`;
    timerRef.current = window.setTimeout(() => {
      setIsProcessing(false);
      onConfirm(method, ref);
    }, 450);
  };

  return (
    <div
      dir={isRtl ? 'rtl' : 'ltr'}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 backdrop-blur-[2px] p-4 wn-no-print"
      onClick={onClose}
    >
      <form
        onSubmit={handleConfirm}
        onClick={(e) => e.stopPropagation()}
        className="wn-stage-enter w-full max-w-md rounded-[24px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-lg)] overflow-hidden"
      >
        {/* Header tinted with Yape / Plin Peru brand accent */}
        <div
          className="px-5 py-4 text-white flex items-center justify-between transition-colors duration-300"
          style={{ backgroundColor: brandColor }}
        >
          <div>
            <h2 className="font-display text-[19px] font-bold">
              {isYape ? t('payWithYape') : t('payWithPlin')}
            </h2>
            <p className="text-xs text-white/85 truncate max-w-[260px]">{job.title}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label={t('close')}
            className="w-8 h-8 rounded-full bg-white/20 hover:bg-white/30 inline-flex items-center justify-center cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-5 space-y-4">
          {/* Method toggle */}
          <div className="grid grid-cols-2 gap-1.5 rounded-full bg-[var(--wn-surface-low)] p-1">
            <button
              type="button"
              onClick={() => setMethod('yape')}
              className={`py-2 rounded-full text-xs font-bold transition cursor-pointer ${
                isYape ? 'bg-[#742384] text-white shadow-sm' : 'text-[var(--wn-ink-variant)]'
              }`}
            >
              Yape
            </button>
            <button
              type="button"
              onClick={() => setMethod('plin')}
              className={`py-2 rounded-full text-xs font-bold transition cursor-pointer ${
                !isYape ? 'bg-[#008C9E] text-white shadow-sm' : 'text-[var(--wn-ink-variant)]'
              }`}
            >
              Plin
            </button>
          </div>

          {/* QR display */}
          <div className="text-center space-y-2 rounded-[16px] bg-[var(--wn-surface-low)] p-4 border border-[var(--wn-outline-variant)]/30">
            <div className="text-sm font-semibold text-[var(--wn-ink)]">{t('scanQrTitle')}</div>
            <DeterministicQr seed={`${method}-${job.id}-${job.price}`} color={brandColor} />
            <p className="text-xs text-[var(--wn-ink-variant)]">{t('scanQrSub')}</p>

            {/* Copyable phone number */}
            <div className="inline-flex items-center gap-2 rounded-full bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/50 px-3.5 py-1.5 mt-1">
              <span className="text-[11px] text-[var(--wn-ink-variant)]">{t('phoneToPay')}:</span>
              <span className="font-mono-num text-xs font-bold text-[var(--wn-ink)]">{phone}</span>
              <button
                type="button"
                onClick={handleCopy}
                aria-label={t('copyNumber')}
                className="text-[var(--wn-primary)] hover:opacity-80 cursor-pointer"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-[var(--wn-success)]" /> : <Copy className="w-3.5 h-3.5" />}
              </button>
            </div>
          </div>

          {/* Fee breakdown */}
          <div className="rounded-[14px] bg-[var(--wn-surface-low)]/70 p-3.5 space-y-1.5 text-xs">
            <div className="flex justify-between text-[var(--wn-ink-variant)]">
              <span>{t('subtotal')}</span>
              <span className="font-mono-num">S/ {net.toFixed(2)}</span>
            </div>
            <div className="flex justify-between text-[var(--wn-ink-variant)]">
              <span>{t('platformFeeLabel')}</span>
              <span className="font-mono-num">S/ {fee.toFixed(2)}</span>
            </div>
            <div className="flex justify-between font-bold text-sm text-[var(--wn-ink)] pt-1.5 border-t border-[var(--wn-outline-variant)]/40">
              <span>{t('totalAmount')}</span>
              <span className="font-mono-num" style={{ color: brandColor }}>
                {money(job.price)}
              </span>
            </div>
          </div>

          {/* Optional operation code */}
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-[var(--wn-ink)]">
              {t('opCodeOptional')}
            </label>
            <input
              type="text"
              value={opCode}
              onChange={(e) => setOpCode(e.target.value)}
              placeholder={isYape ? 'Ej. YP-948210' : 'Ej. PL-302941'}
              className="w-full min-h-[44px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 px-3.5 font-mono-num text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
            />
          </div>

          <Button
            type="submit"
            size="lg"
            loading={isProcessing}
            className="w-full text-white"
            style={{ backgroundColor: brandColor }}
          >
            {!isProcessing && <ShieldCheck className="w-4 h-4" />}
            <span>
              {t('confirmPayment')} • {money(job.price)}
            </span>
          </Button>
        </div>
      </form>
    </div>
  );
}
