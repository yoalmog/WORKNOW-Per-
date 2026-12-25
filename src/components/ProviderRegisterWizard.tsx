import { useState } from 'react';
import { ArrowLeft, Check, CheckCircle2, HardHat } from 'lucide-react';
import { CATEGORIES, COPY, DISTRICTS_BY_CITY } from '../data/worknowData';
import type { CategoryKey, Locale, ProviderApplication } from '../types/database';
import { Button, CategoryIcon } from './ui';
import { PhotoPicker } from './PhotoPicker';

type Props = {
  locale: Locale;
  city: string;
  onBack: () => void;
  onSubmitted: (app: ProviderApplication) => void;
  onGoToAdmin: () => void;
};

export function ProviderRegisterWizard({ locale, city, onBack, onSubmitted, onGoToAdmin }: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const districts = DISTRICTS_BY_CITY[city] ?? DISTRICTS_BY_CITY['Cusco, Perú'];

  const [step, setStep] = useState<1 | 2 | 3 | 4>(1);
  const [fullName, setFullName] = useState('');
  const [specialty, setSpecialty] = useState('');
  const [zone, setZone] = useState(districts[0]);
  const [selectedCats, setSelectedCats] = useState<CategoryKey[]>(['electricity']);
  const [experienceYears, setExperienceYears] = useState('4');
  const [bio, setBio] = useState('');
  const [photos, setPhotos] = useState<string[]>([]);
  const [error, setError] = useState('');

  const toggleCat = (key: CategoryKey) => {
    setSelectedCats((prev) =>
      prev.includes(key) ? (prev.length > 1 ? prev.filter((k) => k !== key) : prev) : [...prev, key],
    );
  };

  const handleNextFrom1 = () => {
    if (fullName.trim().length < 2) {
      setError(t('fullNameLabel'));
      return;
    }
    setError('');
    setStep(2);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const primaryCatKey = selectedCats[0] ?? 'electricity';
    const primaryCat = CATEGORIES.find((c) => c.key === primaryCatKey) ?? CATEGORIES[0];
    const app: ProviderApplication = {
      id: `app-${Date.now()}`,
      providerId: `pro-${Date.now()}`,
      fullName: fullName.trim(),
      specialty: specialty.trim() || primaryCat.name[locale],
      bio: bio.trim() || `${primaryCat.helper[locale]} — ${zone}`,
      categories: selectedCats.map((k) => CATEGORIES.find((c) => c.key === k)?.name.es ?? k),
      categoryKey: primaryCatKey,
      zone: `${zone}, ${city.split(',')[0]}`,
      city,
      experienceYears: Math.max(1, Number(experienceYears) || 1),
      avatarUrl: photos[0],
      documentsStatus: 'pending',
      documentsLabel: photos.length > 0 ? 'DNI adjunto' : 'DNI pendiente',
      status: 'pending',
      createdAt: new Date().toISOString().slice(0, 10),
    };
    onSubmitted(app);
    setStep(4);
  };

  if (step === 4) {
    return (
      <div className="max-w-md mx-auto rounded-[24px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-8 shadow-[var(--wn-shadow-md)] text-center space-y-4 my-6">
        <div className="w-16 h-16 rounded-full bg-[var(--wn-success-container)] text-[var(--wn-success)] flex items-center justify-center mx-auto">
          <CheckCircle2 className="w-9 h-9" />
        </div>
        <h1 className="font-display text-[24px] font-bold text-[var(--wn-ink)]">
          {t('applicationSentTitle')}
        </h1>
        <p className="text-sm text-[var(--wn-ink-variant)] leading-relaxed">
          {t('applicationSentSub')}
        </p>
        <div className="space-y-2.5 pt-2">
          <Button size="lg" className="w-full" onClick={onGoToAdmin}>
            {t('goToAdmin')}
          </Button>
          <Button size="lg" variant="secondary" className="w-full" onClick={onBack}>
            {t('backHome')}
          </Button>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-lg mx-auto space-y-6">
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => (step === 1 ? onBack() : setStep((s) => (s - 1) as 1 | 2 | 3))}
          aria-label={t('back')}
          className="w-9 h-9 rounded-full inline-flex items-center justify-center text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
        >
          <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
        </button>
        <h1 className="font-display text-[22px] font-bold text-[var(--wn-ink)]">
          {t('proOnboardingTitle')}
        </h1>
      </div>

      {/* 3-Step Indicator matching mockup PNG */}
      <div className="flex items-center justify-between px-4">
        {[
          { num: 1, label: t('stepData') },
          { num: 2, label: t('stepCategories') },
          { num: 3, label: t('stepProfile') },
        ].map((s, idx) => (
          <div key={s.num} className="flex items-center flex-1 last:flex-none">
            <div className="flex flex-col items-center gap-1.5">
              <div
                className={`w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold transition ${
                  step > s.num
                    ? 'bg-[var(--wn-success)] text-white'
                    : step === s.num
                      ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)] ring-4 ring-[var(--wn-secondary-container)]'
                      : 'bg-[var(--wn-surface-high)] text-[var(--wn-ink-variant)]'
                }`}
              >
                {step > s.num ? <Check className="w-4 h-4" /> : s.num}
              </div>
              <span className="text-[11px] font-semibold text-[var(--wn-ink-variant)]">
                {s.label}
              </span>
            </div>
            {idx < 2 && (
              <div
                className={`flex-1 h-0.5 mx-2 mb-5 rounded-full ${
                  step > s.num ? 'bg-[var(--wn-primary)]' : 'bg-[var(--wn-outline-variant)]/50'
                }`}
              />
            )}
          </div>
        ))}
      </div>

      <form
        onSubmit={handleSubmit}
        className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-6 shadow-[var(--wn-shadow-sm)] space-y-5"
      >
        {step === 1 && (
          <>
            <div className="flex flex-col items-center text-center gap-2">
              <div className="w-16 h-16 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] flex items-center justify-center">
                <HardHat className="w-8 h-8" />
              </div>
              <h2 className="font-display text-[18px] font-semibold text-[var(--wn-ink)]">
                {t('completeProProfile')}
              </h2>
            </div>

            <div className="space-y-2">
              <label className="text-sm font-semibold text-[var(--wn-ink)]">
                {t('fullNameLabel')}
              </label>
              <input
                type="text"
                value={fullName}
                onChange={(e) => {
                  setFullName(e.target.value);
                  setError('');
                }}
                placeholder="Ej. Juan Pérez"
                className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 px-4 text-sm text-[var(--wn-ink)]"
              />
            </div>

            <div className="space-y-2">
              <label className="text-sm font-semibold text-[var(--wn-ink)]">
                {t('specialtyLabel')}
              </label>
              <input
                type="text"
                value={specialty}
                onChange={(e) => setSpecialty(e.target.value)}
                placeholder="Ej. Electricista certificado"
                className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 px-4 text-sm text-[var(--wn-ink)]"
              />
            </div>

            <div className="space-y-2">
              <label className="text-sm font-semibold text-[var(--wn-ink)]">{t('zoneLabel')}</label>
              <select
                value={zone}
                onChange={(e) => setZone(e.target.value)}
                className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 px-4 text-sm text-[var(--wn-ink)]"
              >
                {districts.map((d) => (
                  <option key={d} value={d}>
                    {d}
                  </option>
                ))}
              </select>
            </div>

            {error && (
              <div className="rounded-[10px] bg-[var(--wn-error-container)] text-[var(--wn-on-error-container)] px-3 py-2 text-xs font-medium">
                {error}
              </div>
            )}

            <Button type="button" size="lg" className="w-full" onClick={handleNextFrom1}>
              {t('continueBtn')}
            </Button>
          </>
        )}

        {step === 2 && (
          <>
            <h2 className="font-display text-[18px] font-semibold text-[var(--wn-ink)]">
              {t('stepCategories')}
            </h2>
            <div className="grid grid-cols-2 gap-3">
              {CATEGORIES.map((cat) => {
                const active = selectedCats.includes(cat.key);
                return (
                  <button
                    key={cat.key}
                    type="button"
                    onClick={() => toggleCat(cat.key)}
                    className={`rounded-[16px] border p-4 flex flex-col items-center gap-2 text-center transition cursor-pointer ${
                      active
                        ? 'border-[var(--wn-primary)] bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)]'
                        : 'border-[var(--wn-outline-variant)]/50 bg-[var(--wn-surface-low)] text-[var(--wn-ink)]'
                    }`}
                  >
                    <CategoryIcon categoryKey={cat.key} className="w-6 h-6" />
                    <span className="text-xs font-semibold">{cat.name[locale]}</span>
                  </button>
                );
              })}
            </div>
            <Button type="button" size="lg" className="w-full" onClick={() => setStep(3)}>
              {t('continueBtn')}
            </Button>
          </>
        )}

        {step === 3 && (
          <>
            <div className="space-y-2">
              <label className="text-sm font-semibold text-[var(--wn-ink)]">
                {t('experienceYearsLabel')}
              </label>
              <input
                type="number"
                min="1"
                max="50"
                value={experienceYears}
                onChange={(e) => setExperienceYears(e.target.value)}
                className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 px-4 font-mono-num text-sm text-[var(--wn-ink)]"
              />
            </div>

            <div className="space-y-2">
              <label className="text-sm font-semibold text-[var(--wn-ink)]">{t('bioLabel')}</label>
              <textarea
                rows={3}
                value={bio}
                onChange={(e) => setBio(e.target.value)}
                placeholder={t('bioLabel')}
                className="w-full rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 p-3.5 text-sm text-[var(--wn-ink)]"
              />
            </div>

            <PhotoPicker
              locale={locale}
              photos={photos}
              onChange={setPhotos}
              label={
                locale === 'he'
                  ? 'תמונת פרופיל / תעודת זהות'
                  : locale === 'en'
                    ? 'Profile photo / ID'
                    : 'Foto de perfil / DNI'
              }
              helper={
                locale === 'he'
                  ? 'העלה תמונה כדי לזרז את תהליך האימות'
                  : locale === 'en'
                    ? 'Upload a photo to speed up verification'
                    : 'Sube una foto para agilizar la verificación'
              }
              maxCount={2}
            />

            <Button type="submit" size="lg" className="w-full">
              {t('submitApplication')}
            </Button>
          </>
        )}
      </form>
    </div>
  );
}
