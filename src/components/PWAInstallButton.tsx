import { useState } from 'react';
import { Download, PlusSquare, Share, Smartphone, X } from 'lucide-react';
import { COPY } from '../data/worknowData';
import { usePWAInstall } from '../hooks/usePWAInstall';
import type { Locale } from '../types/database';
import { Button } from './ui';

type Props = {
  locale: Locale;
  variant?: 'card' | 'sidebar';
};

export function PWAInstallButton({ locale, variant = 'card' }: Props) {
  const { canPrompt, isInstalled, isIOS, promptInstall } = usePWAInstall();
  const [showIosGuide, setShowIosGuide] = useState(false);
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;

  if (isInstalled) return null;
  if (!canPrompt && !isIOS) return null;

  const handleClick = async () => {
    if (canPrompt) {
      await promptInstall();
    } else if (isIOS) {
      setShowIosGuide(true);
    }
  };

  return (
    <>
      {variant === 'sidebar' ? (
        <button
          type="button"
          onClick={handleClick}
          className="w-full flex items-center gap-3 rounded-full px-4 py-2.5 text-sm font-semibold bg-[var(--wn-secondary-container)]/70 hover:bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] transition cursor-pointer"
        >
          <Download className="w-4 h-4 shrink-0" />
          <span className="truncate">{t('installApp')}</span>
        </button>
      ) : (
        <div className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-primary)]/25 p-4 flex items-center justify-between gap-3 shadow-[var(--wn-shadow-sm)]">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] flex items-center justify-center shrink-0">
              <Smartphone className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <div className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                {t('installReady')}
              </div>
              <div className="text-xs text-[var(--wn-ink-variant)] line-clamp-1">
                {t('installAppSub')}
              </div>
            </div>
          </div>
          <Button size="sm" onClick={handleClick} className="shrink-0">
            <Download className="w-4 h-4" />
            <span>{t('installApp')}</span>
          </Button>
        </div>
      )}

      {showIosGuide && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-end sm:items-center justify-center p-4"
          onClick={() => setShowIosGuide(false)}
        >
          <div
            className="w-full max-w-sm rounded-[24px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-6 shadow-2xl space-y-4"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-3">
              <h3 className="font-display text-lg font-bold text-[var(--wn-ink)]">
                {t('iosInstallTitle')}
              </h3>
              <button
                type="button"
                onClick={() => setShowIosGuide(false)}
                aria-label={t('close')}
                className="w-8 h-8 rounded-full bg-[var(--wn-surface-low)] text-[var(--wn-ink)] flex items-center justify-center cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <ol className="space-y-3 text-sm text-[var(--wn-ink)]">
              <li className="flex items-center gap-3">
                <span className="w-7 h-7 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center shrink-0">
                  <Share className="w-4 h-4" />
                </span>
                <span>{t('iosInstallStep1')}</span>
              </li>
              <li className="flex items-center gap-3">
                <span className="w-7 h-7 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center shrink-0">
                  <PlusSquare className="w-4 h-4" />
                </span>
                <span>{t('iosInstallStep2')}</span>
              </li>
              <li className="flex items-center gap-3">
                <span className="w-7 h-7 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center shrink-0 font-bold text-xs">
                  3
                </span>
                <span>{t('iosInstallStep3')}</span>
              </li>
            </ol>
            <Button className="w-full" onClick={() => setShowIosGuide(false)}>
              {t('gotIt')}
            </Button>
          </div>
        </div>
      )}
    </>
  );
}
