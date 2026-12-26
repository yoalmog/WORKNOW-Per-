import { useState } from 'react';
import { ArrowLeft, ChevronRight, Eye, EyeOff, Lock, Mail, User } from 'lucide-react';
import { hasAuthValidationErrors, validateAuthInput } from '../domain/authValidation';
import { COPY, MACHU_PICCHU_HERO_URL } from '../data/worknowData';
import type { AuthUser, Locale } from '../types/database';
import { Button, WorknowLogo } from './ui';

type Props = {
  stage: 'onboarding' | 'auth';
  locale: Locale;
  onLocaleChange: (next: Locale) => void;
  onGoToAuth: () => void;
  onBackToOnboarding: () => void;
  onAuthenticated: (user: AuthUser) => void;
};

export function OnboardingAuth({
  stage,
  locale,
  onLocaleChange,
  onGoToAuth,
  onBackToOnboarding,
  onAuthenticated,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [authMode, setAuthMode] = useState<'sign_in' | 'sign_up'>('sign_in');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPw, setShowPw] = useState(false);
  const [error, setError] = useState('');

  if (stage === 'onboarding') {
    return (
      <div
        dir={isRtl ? 'rtl' : 'ltr'}
        className="min-h-screen w-full relative flex flex-col justify-between overflow-hidden bg-[#EA580C]"
      >
        {/* Full-bleed Machu Picchu background */}
        <img
          src={MACHU_PICCHU_HERO_URL}
          alt="Machu Picchu, Cusco, Perú"
          className="absolute inset-0 w-full h-full object-cover object-center"
        />
        {/* Clean top fade for logo legibility & deep warm bottom scrim for CTA */}
        <div className="absolute inset-0 bg-gradient-to-b from-white/95 via-white/40 via-40% to-[#431407]/85" />

        {/* Language chips top-right */}
        <div className="relative z-10 flex items-center justify-end gap-1.5 p-5">
          {(['es', 'en', 'he'] as Locale[]).map((code) => (
            <button
              key={code}
              type="button"
              onClick={() => onLocaleChange(code)}
              className={`px-3 py-1 rounded-full text-xs font-bold uppercase transition cursor-pointer ${
                locale === code
                  ? 'bg-[var(--wn-primary)] text-white shadow-sm'
                  : 'bg-white/75 text-[#181C1C] hover:bg-white'
              }`}
            >
              {code}
            </button>
          ))}
        </div>

        {/* Center Brand Identity */}
        <div className="relative z-10 flex flex-col items-center text-center px-6 -mt-20 space-y-3 max-w-md mx-auto">
          <div className="scale-125 mb-2">
            <WorknowLogo />
          </div>
          <p className="text-sm font-semibold text-[#7C2D12] tracking-wide">
            {t('onboardingTagline')}
          </p>
          <p className="text-sm text-[#181C1C]/85 max-w-xs leading-relaxed">
            {t('onboardingSubtitle')}
          </p>
        </div>

        {/* Bottom CTAs */}
        <div className="relative z-10 w-full max-w-sm mx-auto px-6 pb-10 space-y-3">
          <Button size="lg" className="w-full" onClick={onGoToAuth}>
            <span>{t('getStarted')}</span>
            <ChevronRight className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
          </Button>
          <button
            type="button"
            onClick={onGoToAuth}
            className="w-full py-2.5 text-sm font-semibold text-white hover:underline cursor-pointer"
          >
            {t('signIn')}
          </button>
        </div>
      </div>
    );
  }

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const errs = validateAuthInput({ email, password, fullName, mode: authMode });
    if (hasAuthValidationErrors(errs)) {
      setError(errs.fullName || errs.email || errs.password);
      return;
    }
    setError('');
    const displayName =
      fullName.trim() ||
      email
        .split('@')[0]
        .replace(/[._-]/g, ' ')
        .replace(/\b\w/g, (c) => c.toUpperCase());

    onAuthenticated({
      name: displayName,
      email: email.trim().toLowerCase(),
      provider: 'email',
    });
  };

  return (
    <div
      dir={isRtl ? 'rtl' : 'ltr'}
      className="min-h-screen bg-[var(--wn-bg)] flex flex-col justify-between"
    >
      {/* Curved top orange wave accent */}
      <div className="relative h-28 bg-[var(--wn-primary-container)] rounded-b-[42px] overflow-hidden shrink-0">
        <div className="absolute -bottom-10 -start-10 w-56 h-32 rounded-full bg-[var(--wn-secondary-container)]/35" />
        <div className="absolute -top-6 end-0 w-44 h-44 rounded-full bg-[var(--wn-primary)]/40" />
        <div className="relative z-10 p-5 flex items-center justify-between">
          <button
            type="button"
            onClick={onBackToOnboarding}
            aria-label={t('back')}
            className="w-9 h-9 rounded-full bg-white/20 text-white inline-flex items-center justify-center hover:bg-white/30 cursor-pointer"
          >
            <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
          </button>
          <div className="flex gap-1">
            {(['es', 'en', 'he'] as Locale[]).map((code) => (
              <button
                key={code}
                type="button"
                onClick={() => onLocaleChange(code)}
                className={`px-2.5 py-1 rounded-full text-[11px] font-bold uppercase cursor-pointer ${
                  locale === code ? 'bg-white text-[#C2410C]' : 'bg-white/20 text-white'
                }`}
              >
                {code}
              </button>
            ))}
          </div>
        </div>
      </div>

      <main className="flex-1 w-full max-w-md mx-auto px-6 py-8 flex flex-col justify-center gap-6">
        <div className="space-y-1">
          <h1 className="font-display text-[30px] font-bold text-[var(--wn-ink)]">
            {authMode === 'sign_in' ? t('welcome') : t('createAccount')}
          </h1>
          <p className="text-sm text-[var(--wn-ink-variant)]">
            {authMode === 'sign_in' ? t('signInSub') : t('createAccountSub')}
          </p>
        </div>

        {/* Quick Google sign-in button */}
        <button
          type="button"
          onClick={() =>
            onAuthenticated({
              name: 'Usuario WORKNOW',
              email: 'usuario@worknow.pe',
              provider: 'google',
            })
          }
          className="w-full min-h-[48px] rounded-full bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)] shadow-[var(--wn-shadow-sm)] flex items-center justify-center gap-2.5 text-sm font-semibold text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
        >
          <span className="font-display font-bold text-[#C2410C]">G</span>
          <span>{t('continueGoogle')}</span>
        </button>

        <div className="flex items-center gap-3 text-xs text-[var(--wn-ink-subtle)]">
          <span className="h-px flex-1 bg-[var(--wn-outline-variant)]/60" />
          <span>{t('orDivider')}</span>
          <span className="h-px flex-1 bg-[var(--wn-outline-variant)]/60" />
        </div>

        <form onSubmit={handleSubmit} className="space-y-3.5">
          {authMode === 'sign_up' && (
            <div className="relative">
              <User className="w-4 h-4 text-[var(--wn-ink-variant)] absolute start-4 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={fullName}
                onChange={(e) => {
                  setFullName(e.target.value);
                  setError('');
                }}
                placeholder={t('fullNameLabel')}
                className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 ps-11 pe-4 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-2 focus:outline-[var(--wn-primary)]"
              />
            </div>
          )}

          <div className="relative">
            <Mail className="w-4 h-4 text-[var(--wn-ink-variant)] absolute start-4 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="email"
              value={email}
              onChange={(e) => {
                setEmail(e.target.value);
                setError('');
              }}
              placeholder={t('emailLabel')}
              className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 ps-11 pe-4 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-2 focus:outline-[var(--wn-primary)]"
            />
          </div>

          <div className="relative">
            <Lock className="w-4 h-4 text-[var(--wn-ink-variant)] absolute start-4 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type={showPw ? 'text' : 'password'}
              value={password}
              onChange={(e) => {
                setPassword(e.target.value);
                setError('');
              }}
              placeholder={t('passwordLabel')}
              className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 ps-11 pe-11 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-2 focus:outline-[var(--wn-primary)]"
            />
            <button
              type="button"
              onClick={() => setShowPw((v) => !v)}
              aria-label="Toggle password"
              className="absolute end-3 top-1/2 -translate-y-1/2 p-1 text-[var(--wn-ink-variant)] cursor-pointer"
            >
              {showPw ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
            </button>
          </div>

          {error && (
            <div className="rounded-[10px] bg-[var(--wn-error-container)] text-[var(--wn-on-error-container)] px-3.5 py-2 text-xs font-medium">
              {error}
            </div>
          )}

          <Button type="submit" size="lg" className="w-full mt-1">
            {authMode === 'sign_in' ? t('signIn') : t('createAccount')}
          </Button>
        </form>

        <div className="text-center space-y-2 text-sm">
          <p className="text-[var(--wn-ink-variant)]">
            {authMode === 'sign_in' ? t('noAccount') : t('hasAccount')}{' '}
            <button
              type="button"
              onClick={() => {
                setAuthMode((m) => (m === 'sign_in' ? 'sign_up' : 'sign_in'));
                setError('');
              }}
              className="font-semibold text-[var(--wn-primary)] hover:underline cursor-pointer"
            >
              {authMode === 'sign_in' ? t('registerLink') : t('signIn')}
            </button>
          </p>

          <button
            type="button"
            onClick={() =>
              onAuthenticated({
                name: 'Invitado',
                email: 'guest@worknow.pe',
                provider: 'guest',
              })
            }
            className="text-xs font-semibold text-[var(--wn-ink-subtle)] hover:text-[var(--wn-primary)] underline cursor-pointer"
          >
            {t('exploreGuest')}
          </button>
        </div>
      </main>
    </div>
  );
}
