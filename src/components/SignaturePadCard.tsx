import { useEffect, useRef, useState } from 'react';
import { CheckCircle2, Eraser, PenTool } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { JobSignature, Locale } from '../types/database';
import { Button } from './ui';

type Props = {
  locale: Locale;
  defaultSignerName: string;
  signature?: JobSignature;
  readOnly?: boolean;
  onSaveSignature?: (sig: JobSignature) => void;
};

export function SignaturePadCard({
  locale,
  defaultSignerName,
  signature,
  readOnly = false,
  onSaveSignature,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const drawingRef = useRef(false);
  const [hasInk, setHasInk] = useState(false);
  const [signerName, setSignerName] = useState(signature?.signerName || defaultSignerName);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setSignerName(signature?.signerName || defaultSignerName);
  }, [signature?.signerName, defaultSignerName]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas || readOnly || signature) return;
    const rect = canvas.getBoundingClientRect();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = Math.max(1, Math.round(rect.width * dpr));
    canvas.height = Math.max(1, Math.round(rect.height * dpr));
    const ctx = canvas.getContext('2d');
    if (ctx) {
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      ctx.lineWidth = 2.4;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';
      ctx.strokeStyle = '#1C1917';
    }
  }, [readOnly, signature]);

  const getPoint = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const canvas = canvasRef.current!;
    const rect = canvas.getBoundingClientRect();
    return { x: e.clientX - rect.left, y: e.clientY - rect.top };
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const canvas = canvasRef.current;
    const ctx = canvas?.getContext('2d');
    if (!canvas || !ctx) return;
    canvas.setPointerCapture(e.pointerId);
    const { x, y } = getPoint(e);
    ctx.beginPath();
    ctx.moveTo(x, y);
    drawingRef.current = true;
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLCanvasElement>) => {
    if (!drawingRef.current) return;
    const ctx = canvasRef.current?.getContext('2d');
    if (!ctx) return;
    const { x, y } = getPoint(e);
    ctx.lineTo(x, y);
    ctx.stroke();
    setHasInk(true);
  };

  const handlePointerUp = () => {
    drawingRef.current = false;
  };

  const handleClear = () => {
    const canvas = canvasRef.current;
    const ctx = canvas?.getContext('2d');
    if (!canvas || !ctx) return;
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    setHasInk(false);
  };

  const handleSave = () => {
    if (!canvasRef.current || !hasInk || !onSaveSignature) return;
    setSaving(true);
    const dataUrl = canvasRef.current.toDataURL('image/png');
    const signedAt = new Date().toLocaleTimeString(
      locale === 'he' ? 'he-IL' : locale === 'en' ? 'en-US' : 'es-PE',
      { hour: '2-digit', minute: '2-digit' },
    );
    window.setTimeout(() => {
      onSaveSignature({
        signerName: signerName.trim() || defaultSignerName,
        dataUrl,
        signedAt,
      });
      setSaving(false);
    }, 300);
  };

  if (signature) {
    return (
      <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-success)]/35 p-4 shadow-[var(--wn-shadow-sm)] space-y-2.5">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <PenTool className="w-4 h-4 text-[var(--wn-success)]" />
            <h3 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
              {t('signatureTitle')}
            </h3>
          </div>
          <span className="inline-flex items-center gap-1 rounded-full bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-2.5 py-0.5 text-[11px] font-bold">
            <CheckCircle2 className="w-3.5 h-3.5" />
            {t('signatureSavedBadge')}
          </span>
        </div>
        <div className="rounded-[12px] bg-white border border-[var(--wn-outline-variant)]/40 p-2">
          <img
            src={signature.dataUrl}
            alt={signature.signerName}
            className="h-24 w-full object-contain"
          />
        </div>
        <div className="flex items-center justify-between text-xs text-[var(--wn-ink-variant)]">
          <span className="font-semibold text-[var(--wn-ink)]">{signature.signerName}</span>
          <span className="font-mono-num">{signature.signedAt}</span>
        </div>
      </section>
    );
  }

  if (readOnly) return null;

  return (
    <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/45 p-4 shadow-[var(--wn-shadow-sm)] space-y-3">
      <div className="space-y-0.5">
        <div className="flex items-center gap-2">
          <PenTool className="w-4 h-4 text-[var(--wn-primary)]" />
          <h3 className="font-display text-[15px] font-bold text-[var(--wn-ink)]">
            {t('signatureTitle')}
          </h3>
        </div>
        <p className="text-xs text-[var(--wn-ink-variant)]">{t('signatureSub')}</p>
      </div>

      <label className="block space-y-1 text-[11px] font-semibold text-[var(--wn-ink-variant)]">
        <span>{t('signatureSignerLabel')}</span>
        <input
          type="text"
          value={signerName}
          onChange={(e) => setSignerName(e.target.value)}
          className="w-full min-h-[38px] rounded-[10px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
        />
      </label>

      <div className="relative rounded-[14px] bg-white border-2 border-dashed border-[var(--wn-outline-variant)]/70 overflow-hidden touch-none">
        {!hasInk && (
          <div className="pointer-events-none absolute inset-0 flex items-center justify-center text-xs font-medium text-[#78716C]/70 select-none">
            {t('signatureEmptyHint')}
          </div>
        )}
        <canvas
          ref={canvasRef}
          onPointerDown={handlePointerDown}
          onPointerMove={handlePointerMove}
          onPointerUp={handlePointerUp}
          onPointerCancel={handlePointerUp}
          className="w-full h-32 block cursor-crosshair"
        />
      </div>

      <div className="flex items-center justify-end gap-2">
        <Button size="sm" variant="ghost" onClick={handleClear} disabled={!hasInk}>
          <Eraser className="w-3.5 h-3.5" />
          {t('signatureClearBtn')}
        </Button>
        <Button size="sm" loading={saving} disabled={!hasInk} onClick={handleSave}>
          {t('signatureSaveBtn')}
        </Button>
      </div>
    </section>
  );
}
