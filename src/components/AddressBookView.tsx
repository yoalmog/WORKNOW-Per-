import { useState } from 'react';
import { ArrowLeft, MapPin, Plus, Trash2 } from 'lucide-react';
import { CITY_OPTIONS, COPY, DISTRICTS_BY_CITY } from '../data/worknowData';
import type { Locale, SavedAddress } from '../types/database';
import { Button } from './ui';

type Props = {
  locale: Locale;
  addresses: SavedAddress[];
  onBack: () => void;
  onAdd: (addr: Omit<SavedAddress, 'id'>) => void;
  onDelete: (id: string) => void;
};

export function AddressBookView({ locale, addresses, onBack, onAdd, onDelete }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';

  const [label, setLabel] = useState('');
  const [city, setCity] = useState(CITY_OPTIONS[0].label);
  const districts = DISTRICTS_BY_CITY[city] ?? DISTRICTS_BY_CITY['Cusco, Perú'];
  const [district, setDistrict] = useState(districts[0]);
  const [street, setStreet] = useState('');
  const [accessNote, setAccessNote] = useState('');

  const handleCityChange = (nextCity: string) => {
    setCity(nextCity);
    const list = DISTRICTS_BY_CITY[nextCity] ?? DISTRICTS_BY_CITY['Cusco, Perú'];
    setDistrict(list[0]);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!label.trim() || !street.trim()) return;
    onAdd({
      label: label.trim(),
      city,
      district,
      street: street.trim(),
      accessNote: accessNote.trim() || undefined,
    });
    setLabel('');
    setStreet('');
    setAccessNote('');
  };

  return (
    <div className="max-w-2xl mx-auto space-y-5">
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onBack}
          aria-label={t('back')}
          className="w-9 h-9 rounded-full inline-flex items-center justify-center text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
        >
          <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
        </button>
        <div>
          <h1 className="font-display text-[22px] font-bold text-[var(--wn-ink)]">
            {t('addressBookTitle')}
          </h1>
          <p className="text-xs text-[var(--wn-ink-variant)]">{t('addressBookSub')}</p>
        </div>
      </div>

      {/* Add address form */}
      <form
        onSubmit={handleSubmit}
        className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-3"
      >
        <div className="grid gap-3 sm:grid-cols-2">
          <input
            type="text"
            value={label}
            onChange={(e) => setLabel(e.target.value)}
            placeholder={t('addressLabelInput')}
            className="h-11 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3.5 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
          <select
            value={city}
            onChange={(e) => handleCityChange(e.target.value)}
            className="h-11 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3.5 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          >
            {CITY_OPTIONS.map((c) => (
              <option key={c.key} value={c.label}>
                {c.label}
              </option>
            ))}
          </select>
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <select
            value={district}
            onChange={(e) => setDistrict(e.target.value)}
            className="h-11 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3.5 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          >
            {districts.map((d) => (
              <option key={d} value={d}>
                {d}
              </option>
            ))}
          </select>
          <input
            type="text"
            value={street}
            onChange={(e) => setStreet(e.target.value)}
            placeholder={t('addressStreetInput')}
            className="h-11 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3.5 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
        </div>

        <input
          type="text"
          value={accessNote}
          onChange={(e) => setAccessNote(e.target.value)}
          placeholder={t('addressNoteInput')}
          className="w-full h-11 rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 px-3.5 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
        />

        <Button type="submit" disabled={!label.trim() || !street.trim()}>
          <Plus className="w-4 h-4" />
          <span>{t('addAddressBtn')}</span>
        </Button>
      </form>

      {/* Saved list */}
      {addresses.length === 0 ? (
        <div className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-8 text-center text-sm text-[var(--wn-ink-variant)]">
          {t('noSavedAddresses')}
        </div>
      ) : (
        <div className="space-y-3">
          {addresses.map((addr) => (
            <article
              key={addr.id}
              className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] flex items-start justify-between gap-3"
            >
              <div className="flex items-start gap-3 min-w-0">
                <span className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] inline-flex items-center justify-center shrink-0">
                  <MapPin className="w-4 h-4" />
                </span>
                <div className="min-w-0 space-y-0.5">
                  <div className="font-semibold text-sm text-[var(--wn-ink)]">{addr.label}</div>
                  <div className="text-xs text-[var(--wn-ink-variant)]">
                    {addr.street} • {addr.district}, {addr.city.split(',')[0]}
                  </div>
                  {addr.accessNote && (
                    <div className="text-[11px] text-[var(--wn-primary)] font-medium">
                      {addr.accessNote}
                    </div>
                  )}
                </div>
              </div>
              <button
                type="button"
                onClick={() => onDelete(addr.id)}
                aria-label={t('deleteAddress')}
                className="w-8 h-8 rounded-full hover:bg-[var(--wn-error)]/10 text-[var(--wn-ink-variant)] hover:text-[var(--wn-error)] inline-flex items-center justify-center cursor-pointer shrink-0"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </article>
          ))}
        </div>
      )}
    </div>
  );
}
