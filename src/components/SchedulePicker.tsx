import { useMemo, useState } from 'react';
import { Calendar, Clock, Lock } from 'lucide-react';
import { COPY, getUpcomingDays, TIME_SLOTS } from '../data/worknowData';
import type { Locale } from '../types/database';

export function makeSlotKey(dateIso: string, slot: string): string {
  return `${dateIso}|${slot}`;
}

type BookingProps = {
  mode: 'booking';
  locale: Locale;
  blockedSlots: string[];
  selectedDate: string;
  selectedSlot: string;
  onSelect: (dateIso: string, slot: string) => void;
};

type AvailabilityProps = {
  mode: 'availability';
  locale: Locale;
  blockedSlots: string[];
  onToggleBlocked: (slotKey: string) => void;
};

type Props = BookingProps | AvailabilityProps;

export function SchedulePicker(props: Props) {
  const { locale, blockedSlots } = props;
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const days = useMemo(() => getUpcomingDays(7, locale), [locale]);
  const [activeDate, setActiveDate] = useState<string>(
    props.mode === 'booking' && props.selectedDate ? props.selectedDate : days[0].iso,
  );

  const blockedSet = useMemo(() => new Set(blockedSlots), [blockedSlots]);

  const displayDate = props.mode === 'booking' && props.selectedDate ? props.selectedDate : activeDate;

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2 text-xs font-semibold text-[var(--wn-ink-variant)]">
          <Calendar className="w-4 h-4 text-[var(--wn-primary)]" />
          <span>{props.mode === 'availability' ? t('availabilityCalSub') : t('scheduleSub')}</span>
        </div>
        {props.mode === 'booking' && props.selectedSlot && (
          <button
            type="button"
            onClick={() => props.onSelect('', '')}
            className="text-[11px] font-semibold text-[var(--wn-primary)] hover:underline cursor-pointer"
          >
            {t('scheduleOptional')}
          </button>
        )}
      </div>

      {/* 7-day Calendar Strip */}
      <div className="grid grid-cols-7 gap-1.5">
        {days.map((day) => {
          const isSelected = displayDate === day.iso;
          const blockedCount = TIME_SLOTS.filter((s) => blockedSet.has(makeSlotKey(day.iso, s))).length;
          return (
            <button
              key={day.iso}
              type="button"
              onClick={() => {
                setActiveDate(day.iso);
                if (props.mode === 'booking') {
                  props.onSelect(day.iso, props.selectedSlot);
                }
              }}
              className={`rounded-[14px] py-2 px-1 flex flex-col items-center justify-center gap-0.5 transition cursor-pointer border ${
                isSelected
                  ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)] border-[var(--wn-primary)] shadow-[var(--wn-shadow-sm)]'
                  : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink)] border-[var(--wn-outline-variant)]/40 hover:bg-[var(--wn-surface-mid)]'
              }`}
            >
              <span
                className={`text-[10px] font-semibold capitalize ${
                  isSelected ? 'text-white/85' : 'text-[var(--wn-ink-variant)]'
                }`}
              >
                {day.weekday}
              </span>
              <span className="font-display text-base font-bold leading-tight tabular-nums">
                {day.dayNum}
              </span>
              {blockedCount > 0 && (
                <span
                  className={`w-1.5 h-1.5 rounded-full ${
                    isSelected ? 'bg-[#FCD34D]' : 'bg-[var(--wn-tertiary)]'
                  }`}
                />
              )}
            </button>
          );
        })}
      </div>

      {/* Time Window Slots */}
      <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
        {TIME_SLOTS.map((slot) => {
          const key = makeSlotKey(displayDate, slot);
          const isBlocked = blockedSet.has(key);

          if (props.mode === 'availability') {
            return (
              <button
                key={key}
                type="button"
                onClick={() => props.onToggleBlocked(key)}
                className={`rounded-[12px] px-3 py-2.5 flex items-center justify-between gap-2 text-xs font-semibold border transition cursor-pointer ${
                  isBlocked
                    ? 'bg-[var(--wn-error)]/10 text-[var(--wn-error)] border-[var(--wn-error)]/30 line-through'
                    : 'bg-[#DCFCE7]/60 dark:bg-[#15803D]/20 text-[#15803D] dark:text-[#4ADE80] border-[#15803D]/25 hover:bg-[#DCFCE7]'
                }`}
              >
                <span className="font-mono-num">{slot}</span>
                {isBlocked ? (
                  <Lock className="w-3.5 h-3.5 shrink-0" />
                ) : (
                  <Clock className="w-3.5 h-3.5 shrink-0" />
                )}
              </button>
            );
          }

          const isPicked = props.selectedDate === displayDate && props.selectedSlot === slot;
          return (
            <button
              key={key}
              type="button"
              disabled={isBlocked}
              onClick={() => props.onSelect(displayDate, isPicked ? '' : slot)}
              className={`rounded-[12px] px-3 py-2.5 flex items-center justify-center gap-1.5 text-xs font-mono-num font-semibold border transition ${
                isBlocked
                  ? 'bg-[var(--wn-surface-low)] text-[var(--wn-ink-subtle)] border-[var(--wn-outline-variant)]/25 opacity-55 line-through cursor-not-allowed'
                  : isPicked
                    ? 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] border-[var(--wn-primary)] shadow-[var(--wn-shadow-sm)] cursor-pointer'
                    : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink)] border-[var(--wn-outline-variant)]/40 hover:bg-[var(--wn-surface-mid)] cursor-pointer'
              }`}
            >
              {isBlocked ? (
                <Lock className="w-3 h-3" />
              ) : (
                <Clock className="w-3 h-3 text-[var(--wn-primary)]" />
              )}
              <span>{slot}</span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
