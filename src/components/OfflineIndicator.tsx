import { useEffect, useState } from 'react';
import { Wifi, WifiOff } from 'lucide-react';
import { COPY } from '../data/worknowData';
import type { Locale } from '../types/database';

type Props = {
  locale: Locale;
};

export function OfflineIndicator({ locale }: Props) {
  const [isOnline, setIsOnline] = useState(
    typeof navigator !== 'undefined' ? navigator.onLine : true,
  );
  const [showBackOnline, setShowBackOnline] = useState(false);
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;

  useEffect(() => {
    const handleOnline = () => {
      setIsOnline(true);
      setShowBackOnline(true);
      const timer = window.setTimeout(() => setShowBackOnline(false), 3000);
      return () => window.clearTimeout(timer);
    };
    const handleOffline = () => {
      setIsOnline(false);
      setShowBackOnline(false);
    };
    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    return () => {
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
    };
  }, []);

  if (isOnline && !showBackOnline) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className={`fixed bottom-20 lg:bottom-5 left-1/2 -translate-x-1/2 z-50 rounded-full px-4 py-2 text-xs font-semibold shadow-lg flex items-center gap-2 transition ${
        isOnline
          ? 'bg-[#15803D] text-white'
          : 'bg-[#1F2937] text-white border border-white/15'
      }`}
    >
      {isOnline ? <Wifi className="w-3.5 h-3.5" /> : <WifiOff className="w-3.5 h-3.5" />}
      <span>{isOnline ? t('backOnline') : t('offlineBanner')}</span>
    </div>
  );
}
