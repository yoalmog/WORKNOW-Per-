import { useMemo, useState } from 'react';
import {
  BarChart3,
  Download,
  FileCheck2,
  Gavel,
  LayoutDashboard,
  Megaphone,
  Search,
  UserPlus,
  Wrench,
} from 'lucide-react';
import { CATEGORIES, COPY, money } from '../data/worknowData';
import { downloadCsv } from '../lib/exportUtils';
import type {
  DisputeRecord,
  DisputeStatus,
  Job,
  Locale,
  PaymentRecord,
  PlatformAnnouncement,
  Provider,
  ProviderApplication,
} from '../types/database';
import { Button, ProviderAvatar } from './ui';

type Props = {
  locale: Locale;
  providers: Provider[];
  applications: ProviderApplication[];
  disputes: DisputeRecord[];
  payments: PaymentRecord[];
  jobs: Job[];
  activeJobsCount: number;
  announcement: PlatformAnnouncement;
  onSaveAnnouncement: (next: PlatformAnnouncement) => void;
  onReviewApplication: (id: string, approve: boolean) => void;
  onSetProviderState: (id: string, state: 'verified' | 'suspended') => void;
  onUpdateDispute: (id: string, status: DisputeStatus) => void;
};

type AdminSection = 'overview' | 'apps' | 'pros' | 'docs' | 'disputes';

export function AdminDashboard({
  locale,
  providers,
  applications,
  disputes,
  payments,
  jobs,
  activeJobsCount,
  announcement,
  onSaveAnnouncement,
  onReviewApplication,
  onSetProviderState,
  onUpdateDispute,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const [section, setSection] = useState<AdminSection>('overview');
  const [search, setSearch] = useState('');
  const [bannerDraft, setBannerDraft] = useState(announcement.message);
  const [bannerEnabled, setBannerEnabled] = useState(announcement.enabled);

  const cityAnalytics = useMemo(() => {
    const cuscoLive = jobs
      .filter((j) => j.city.toLowerCase().includes('cusco'))
      .reduce((s, j) => s + j.price, 0);
    const limaLive = jobs
      .filter((j) => j.city.toLowerCase().includes('lima'))
      .reduce((s, j) => s + j.price, 0);
    return [
      { label: 'Cusco', amount: 18420 + cuscoLive, share: 0 },
      { label: 'Lima', amount: 12860 + limaLive, share: 0 },
    ].map((c, _i, arr) => {
      const max = Math.max(...arr.map((x) => x.amount), 1);
      return { ...c, share: Math.round((c.amount / max) * 100) };
    });
  }, [jobs]);

  const categoryAnalytics = useMemo(() => {
    const base: Record<string, number> = {
      electricity: 9420,
      plumbing: 7850,
      repairs: 6140,
      painting: 4280,
      cleaning: 2390,
      gardening: 1200,
    };
    for (const j of jobs) {
      base[j.categoryKey] = (base[j.categoryKey] ?? 0) + j.price;
    }
    const max = Math.max(...Object.values(base), 1);
    return CATEGORIES.map((c) => ({
      key: c.key,
      label: c.name[locale],
      amount: base[c.key] ?? 0,
      share: Math.round(((base[c.key] ?? 0) / max) * 100),
    })).sort((a, b) => b.amount - a.amount);
  }, [jobs, locale]);

  const pendingApps = applications.filter((a) => a.status === 'pending').length;
  const openDisputes = disputes.filter((d) => d.status === 'open' || d.status === 'investigating').length;

  const filteredApps = applications.filter((a) =>
    `${a.fullName} ${a.specialty} ${a.zone}`.toLowerCase().includes(search.toLowerCase()),
  );

  const navItems: Array<{ key: AdminSection; label: string; icon: typeof LayoutDashboard; count?: number }> = [
    { key: 'overview', label: t('overview'), icon: LayoutDashboard },
    { key: 'apps', label: t('applications'), icon: UserPlus, count: pendingApps },
    { key: 'pros', label: t('professionals'), icon: Wrench },
    { key: 'docs', label: t('documents'), icon: FileCheck2 },
    { key: 'disputes', label: t('disputesNav'), icon: Gavel, count: openDisputes },
  ];

  return (
    <div className="space-y-6">
      {/* Header + Global Search */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <h1 className="font-display text-[24px] font-bold text-[var(--wn-ink)]">
          {navItems.find((n) => n.key === section)?.label ?? t('overview')}
        </h1>

        <div className="flex items-center rounded-full bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/60 px-4 py-2 w-full md:max-w-sm shadow-[var(--wn-shadow-sm)] focus-within:ring-2 focus-within:ring-[var(--wn-primary)]">
          <input
            type="search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder={t('searchPlaceholder')}
            className="flex-1 bg-transparent border-0 p-0 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-none"
          />
          <Search className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
        </div>
      </div>

      {/* Section pill tabs (mirrors the 5 admin sidebar items) */}
      <div className="flex flex-wrap gap-2">
        {navItems.map((item) => {
          const IconComp = item.icon;
          const active = section === item.key;
          return (
            <button
              key={item.key}
              type="button"
              onClick={() => setSection(item.key)}
              className={`inline-flex items-center gap-2 rounded-full px-4 py-2 text-xs font-semibold transition cursor-pointer ${
                active
                  ? 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)]'
                  : 'bg-[var(--wn-surface)] text-[var(--wn-ink-variant)] border border-[var(--wn-outline-variant)]/50 hover:bg-[var(--wn-surface-low)]'
              }`}
            >
              <IconComp className="w-4 h-4" />
              <span>{item.label}</span>
              {item.count !== undefined && item.count > 0 && (
                <span className="rounded-full bg-[var(--wn-error-container)] text-[var(--wn-on-error-container)] px-1.5 py-0.5 text-[10px] font-bold tabular-nums">
                  {item.count}
                </span>
              )}
            </button>
          );
        })}
      </div>

      {/* KPI Summary Row */}
      <section className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1">
          <div className="text-xs text-[var(--wn-ink-variant)]">{t('activePros')}</div>
          <div className="font-display text-[32px] font-bold text-[var(--wn-ink)] tabular-nums leading-tight">
            {409 + providers.filter((p) => p.approvalState === 'verified').length}
          </div>
          <div className="text-xs font-medium text-[var(--wn-success)]">
            {locale === 'he' ? '+18 השבוע' : locale === 'en' ? '+18 this week' : '+18 esta semana'}
          </div>
        </article>

        <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1">
          <div className="text-xs text-[var(--wn-ink-variant)]">{t('pendingApps')}</div>
          <div className="font-display text-[32px] font-bold text-[var(--wn-primary)] tabular-nums leading-tight">
            {pendingApps}
          </div>
          <div className="text-xs text-[var(--wn-ink-variant)]">
            {locale === 'he' ? 'ת״ז ואישור יושר' : locale === 'en' ? 'ID & background' : 'DNI y antecedentes'}
          </div>
        </article>

        <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1">
          <div className="text-xs text-[var(--wn-ink-variant)]">{t('completedJobs')}</div>
          <div className="font-display text-[32px] font-bold text-[var(--wn-ink)] tabular-nums leading-tight">
            {(1284 + activeJobsCount).toLocaleString()}
          </div>
          <div className="text-xs text-[var(--wn-ink-variant)]">
            {locale === 'he' ? 'ממוצע 4.8 ★' : locale === 'en' ? 'Avg 4.8 ★' : 'Promedio 4.8 ★'}
          </div>
        </article>

        <article className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-1">
          <div className="text-xs text-[var(--wn-ink-variant)]">{t('openDisputes')}</div>
          <div className="font-display text-[32px] font-bold text-[var(--wn-tertiary)] tabular-nums leading-tight">
            {openDisputes}
          </div>
          <div className="text-xs text-[var(--wn-ink-variant)]">
            {locale === 'he' ? 'ממתינות למעקב' : locale === 'en' ? 'Needs follow-up' : 'Requieren seguimiento'}
          </div>
        </article>
      </section>

      {/* Revenue Analytics Charts & Global Announcement Banner */}
      {section === 'overview' && (
        <div className="grid gap-4 lg:grid-cols-2">
          <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-4">
            <div className="flex items-center gap-2">
              <BarChart3 className="w-5 h-5 text-[var(--wn-primary)]" />
              <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
                {t('adminAnalyticsTitle')}
              </h2>
            </div>

            <div className="space-y-2.5">
              <div className="text-xs font-semibold text-[var(--wn-ink-variant)]">
                {t('revenueByCity')}
              </div>
              {cityAnalytics.map((c) => (
                <div key={c.label} className="space-y-1">
                  <div className="flex justify-between text-xs font-semibold text-[var(--wn-ink)]">
                    <span>{c.label}</span>
                    <span className="font-mono-num text-[var(--wn-primary)]">{money(c.amount)}</span>
                  </div>
                  <div className="h-2.5 rounded-full bg-[var(--wn-surface-mid)] overflow-hidden">
                    <div
                      className="h-full rounded-full bg-[var(--wn-primary)] transition-all duration-500"
                      style={{ width: `${c.share}%` }}
                    />
                  </div>
                </div>
              ))}
            </div>

            <div className="space-y-2 pt-2 border-t border-[var(--wn-outline-variant)]/30">
              <div className="text-xs font-semibold text-[var(--wn-ink-variant)]">
                {t('revenueByCategory')}
              </div>
              <div className="grid gap-2">
                {categoryAnalytics.slice(0, 4).map((cat) => (
                  <div key={cat.key} className="space-y-1">
                    <div className="flex justify-between text-[11px] font-medium text-[var(--wn-ink)]">
                      <span>{cat.label}</span>
                      <span className="font-mono-num">{money(cat.amount)}</span>
                    </div>
                    <div className="h-2 rounded-full bg-[var(--wn-surface-mid)] overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[var(--wn-primary-container)] transition-all duration-500"
                        style={{ width: `${cat.share}%` }}
                      />
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </section>

          <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] flex flex-col justify-between gap-4">
            <div className="space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Megaphone className="w-5 h-5 text-[var(--wn-primary)]" />
                  <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
                    {t('announcementTitle')}
                  </h2>
                </div>
                <span
                  className={`rounded-full px-2.5 py-0.5 text-[10px] font-bold uppercase ${
                    bannerEnabled
                      ? 'bg-[#DCFCE7] text-[#15803D]'
                      : 'bg-[var(--wn-surface-mid)] text-[var(--wn-ink-variant)]'
                  }`}
                >
                  {bannerEnabled ? t('announcementActive') : t('announcementHidden')}
                </span>
              </div>

              <textarea
                rows={3}
                value={bannerDraft}
                onChange={(e) => setBannerDraft(e.target.value)}
                placeholder={t('announcementPlaceholder')}
                className="w-full rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/60 p-3 text-sm text-[var(--wn-ink)] focus:outline-2 focus:outline-[var(--wn-primary)]"
              />

              <label className="inline-flex items-center gap-2 text-xs font-semibold text-[var(--wn-ink)] cursor-pointer">
                <input
                  type="checkbox"
                  checked={bannerEnabled}
                  onChange={(e) => setBannerEnabled(e.target.checked)}
                  className="w-4 h-4 accent-[#C2410C]"
                />
                <span>{t('announcementActive')}</span>
              </label>
            </div>

            <Button
              size="sm"
              onClick={() =>
                onSaveAnnouncement({
                  enabled: bannerEnabled,
                  message: bannerDraft.trim(),
                  updatedAt: new Date().toISOString().slice(0, 10),
                })
              }
            >
              {t('saveAnnouncement')}
            </Button>
          </section>
        </div>
      )}

      {/* Primary Table: Solicitudes de Ingreso y Documentos */}
      {(section === 'overview' || section === 'apps' || section === 'docs') && (
        <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-sm)] overflow-hidden">
          <div className="px-5 py-4 border-b border-[var(--wn-outline-variant)]/40">
            <h2 className="font-display text-[18px] font-semibold text-[var(--wn-ink)]">
              {t('appsTableTitle')}
            </h2>
            <p className="text-xs text-[var(--wn-ink-variant)]">{t('appsTableSub')}</p>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-start border-collapse">
              <thead>
                <tr className="bg-[var(--wn-surface-low)] border-b border-[var(--wn-outline-variant)]/40 text-xs font-semibold text-[var(--wn-ink-variant)]">
                  <th className="px-5 py-3 text-start">{t('provider')}</th>
                  <th className="px-5 py-3 text-start">{t('specialty')}</th>
                  <th className="px-5 py-3 text-start">{t('zone')}</th>
                  <th className="px-5 py-3 text-start">{t('documents')}</th>
                  <th className="px-5 py-3 text-end">{t('action')}</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--wn-outline-variant)]/30 text-sm">
                {filteredApps.map((app) => (
                  <tr key={app.id} className="hover:bg-[var(--wn-surface-low)]/60">
                    <td className="px-5 py-3.5 font-semibold text-[var(--wn-ink)]">{app.fullName}</td>
                    <td className="px-5 py-3.5 text-[var(--wn-ink-variant)]">{app.specialty}</td>
                    <td className="px-5 py-3.5 text-[var(--wn-ink-variant)]">{app.zone}</td>
                    <td className="px-5 py-3.5">
                      <span
                        className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          app.documentsStatus === 'verified'
                            ? 'bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)]'
                            : 'bg-[var(--wn-surface-high)] text-[var(--wn-ink-variant)]'
                        }`}
                      >
                        {app.documentsLabel}
                      </span>
                    </td>
                    <td className="px-5 py-3.5 text-end">
                      {app.status === 'approved' ? (
                        <span className="inline-flex rounded-full bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-3 py-1 text-xs font-semibold">
                          {t('approved')}
                        </span>
                      ) : app.status === 'rejected' ? (
                        <span className="inline-flex rounded-full bg-[var(--wn-error-container)] text-[var(--wn-on-error-container)] px-3 py-1 text-xs font-semibold">
                          {t('decline')}
                        </span>
                      ) : app.documentsStatus === 'verified' ? (
                        <Button size="sm" onClick={() => onReviewApplication(app.id, true)}>
                          {t('approve')}
                        </Button>
                      ) : (
                        <Button
                          size="sm"
                          variant="secondary"
                          onClick={() => onReviewApplication(app.id, true)}
                        >
                          {t('reviewAction')}
                        </Button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {/* Disputes Summary */}
      {(section === 'overview' || section === 'disputes') && (
        <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="font-display text-[18px] font-semibold text-[var(--wn-ink)]">
              {t('disputesTitle')}
            </h2>
            <span className="font-mono-num text-xs text-[var(--wn-ink-variant)]">
              {openDisputes} {locale === 'he' ? 'פעילות' : locale === 'en' ? 'open' : 'activas'}
            </span>
          </div>

          <div className="grid gap-3 md:grid-cols-2">
            {disputes.map((d) => (
              <article
                key={d.id}
                className="rounded-[12px] bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/40 p-4 flex flex-col justify-between gap-3"
              >
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <div className="font-mono-num text-xs text-[var(--wn-primary)]">#{d.id}</div>
                    <h3 className="font-semibold text-[15px] text-[var(--wn-ink)]">{d.jobTitle}</h3>
                    <p className="text-xs text-[var(--wn-ink-variant)]">
                      {d.partyLabel} • {d.categoryLabel}
                    </p>
                  </div>
                  <span className="rounded-full bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/50 px-2.5 py-0.5 text-[11px] font-semibold text-[var(--wn-ink)] shrink-0">
                    {d.status}
                  </span>
                </div>
                {(d.status === 'open' || d.status === 'investigating') && (
                  <div className="flex flex-wrap gap-2">
                    <Button size="sm" onClick={() => onUpdateDispute(d.id, 'resolved')}>
                      {t('resolve')}
                    </Button>
                    {d.status === 'open' && (
                      <Button
                        size="sm"
                        variant="secondary"
                        onClick={() => onUpdateDispute(d.id, 'investigating')}
                      >
                        {t('investigate')}
                      </Button>
                    )}
                  </div>
                )}
              </article>
            ))}
          </div>
        </section>
      )}

      {/* Active Professionals & Payments */}
      {(section === 'pros' || section === 'overview') && (
        <div className="grid gap-4 lg:grid-cols-2">
          <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-3">
            <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
              {t('professionals')}
            </h2>
            <div className="divide-y divide-[var(--wn-outline-variant)]/30">
              {providers.map((p) => (
                <div key={p.id} className="py-3 first:pt-0 last:pb-0 flex items-center justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    <ProviderAvatar provider={p} size={42} />
                    <div className="min-w-0">
                      <div className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                        {p.name}
                      </div>
                      <div className="text-xs text-[var(--wn-ink-variant)] truncate">
                        {p.trade} • {p.approvalState}
                      </div>
                    </div>
                  </div>
                  {p.approvalState === 'verified' ? (
                    <Button size="sm" variant="secondary" onClick={() => onSetProviderState(p.id, 'suspended')}>
                      {t('suspend')}
                    </Button>
                  ) : (
                    <Button size="sm" onClick={() => onSetProviderState(p.id, 'verified')}>
                      {t('verify')}
                    </Button>
                  )}
                </div>
              ))}
            </div>
          </section>

          <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-3">
            <div className="flex items-center justify-between gap-2 flex-wrap">
              <h2 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
                {t('recentPayments')}
              </h2>
              <Button
                size="sm"
                variant="soft"
                onClick={() =>
                  downloadCsv(
                    'worknow-admin-payments.csv',
                    [
                      'Payment ID',
                      'Job ID',
                      'Title',
                      'Method',
                      'Status',
                      'Gross (S/)',
                      'Fee (S/)',
                      'Reference',
                      'Date',
                    ],
                    payments.map((pay) => [
                      pay.id,
                      pay.jobId,
                      pay.jobTitle,
                      pay.method.toUpperCase(),
                      pay.status,
                      pay.grossAmount.toFixed(2),
                      pay.platformFee.toFixed(2),
                      pay.referenceCode ?? '',
                      pay.createdAt,
                    ]),
                  )
                }
              >
                <Download className="w-3.5 h-3.5" />
                {t('exportCsv')}
              </Button>
            </div>
            <div className="divide-y divide-[var(--wn-outline-variant)]/30">
              {payments.map((pay) => (
                <div key={pay.id} className="py-3 first:pt-0 last:pb-0 flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <div className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                      {pay.jobTitle}
                    </div>
                    <div className="font-mono-num text-xs text-[var(--wn-ink-variant)]">
                      {pay.jobId} • {pay.method} • {pay.status}
                    </div>
                  </div>
                  <div className="font-mono-num font-semibold text-sm text-[var(--wn-primary)] shrink-0">
                    S/ {pay.grossAmount}
                  </div>
                </div>
              ))}
            </div>
          </section>
        </div>
      )}
    </div>
  );
}
