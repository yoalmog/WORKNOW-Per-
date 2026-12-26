import { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  Banknote,
  Bell,
  Briefcase,
  Calendar,
  CheckCircle2,
  ChevronDown,
  ChevronRight,
  ClipboardList,
  Clock,
  Download,
  Globe,
  Grid,
  HardHat,
  Heart,
  HelpCircle,
  Home,
  Info,
  MapPin,
  Megaphone,
  MessageSquare,
  Moon,
  Package,
  Plus,
  ReceiptText,
  Repeat,
  RotateCcw,
  Scale,
  Search,
  Star,
  Upload,
  User,
  Users,
  Wrench,
  X,
  XCircle,
  Zap,
} from 'lucide-react';
import {
  approvePriority,
  claimPriority,
  createAcceptanceState,
  DEFAULT_APPROVAL_WINDOW_MS,
  expirePriority,
  rejectPriority,
  type AcceptanceState,
} from './domain/acceptanceEngine';
import {
  buildChecklistForCategory,
  CATEGORIES,
  CITY_OPTIONS,
  COPY,
  CUSCO_CENTER,
  DISTRICTS_BY_CITY,
  generateSafetyPin,
  HERO_ELECTRICIAN_URL,
  INITIAL_ADDRESSES,
  INITIAL_ANNOUNCEMENT,
  INITIAL_APPLICATIONS,
  INITIAL_DISPUTES,
  INITIAL_JOBS,
  INITIAL_NOTIFICATIONS,
  INITIAL_PAYMENTS,
  INITIAL_PROVIDERS,
  LIMA_CENTER,
  money,
  PRICE_GUIDE,
  SERVICE_BUNDLES,
  timeLabel,
  type ServiceBundle,
} from './data/worknowData';
import { downloadJson } from './lib/exportUtils';
import { loadStored, saveStored, STORAGE_KEYS } from './lib/storage';
import type {
  AppNotification,
  AuthStage,
  AuthUser,
  CategoryKey,
  ChatMessage,
  DisputeReason,
  DisputeRecord,
  DisputeStatus,
  GeoPoint,
  Job,
  JobActivityEvent,
  JobQuote,
  JobSignature,
  JobStatus,
  Locale,
  Mode,
  NotificationKind,
  Page,
  PaymentMethod,
  PaymentRecord,
  PlatformAnnouncement,
  Provider,
  ProviderApplication,
  RecurrenceType,
  SavedAddress,
} from './types/database';
import { AddressBookView } from './components/AddressBookView';
import { AdminDashboard } from './components/AdminDashboard';
import { BeforeAfterSlider } from './components/BeforeAfterSlider';
import { BookingChat } from './components/BookingChat';
import { BookingDisputes } from './components/BookingDisputes';
import { CategoriesView } from './components/CategoriesView';
import { CompareProsModal } from './components/CompareProsModal';
import { ExtraItemsCard } from './components/ExtraItemsCard';
import { FavoritesView } from './components/FavoritesView';
import { GlobalSearchModal } from './components/GlobalSearchModal';
import { HelpCenterView } from './components/HelpCenterView';
import { JobChecklistCard } from './components/JobChecklistCard';
import { JobQuotesCard } from './components/JobQuotesCard';
import { JobReceiptModal } from './components/JobReceiptModal';
import { JobTimelineCard } from './components/JobTimelineCard';
import { LiveTrackingMap } from './components/LiveTrackingMap';
import { LocationPicker } from './components/LocationPicker';
import { NotificationCenter } from './components/NotificationCenter';
import { OfflineIndicator } from './components/OfflineIndicator';
import { OnboardingAuth } from './components/OnboardingAuth';
import { PaymentModal } from './components/PaymentModal';
import { PhotoPicker } from './components/PhotoPicker';
import { ProviderDashboard } from './components/ProviderDashboard';
import { ProviderProfileView } from './components/ProviderProfileView';
import { ProviderRegisterWizard } from './components/ProviderRegisterWizard';
import { PWAInstallButton } from './components/PWAInstallButton';
import { RateServiceView } from './components/RateServiceView';
import { SafetyPinCard } from './components/SafetyPinCard';
import { SchedulePicker } from './components/SchedulePicker';
import { SearchProsView } from './components/SearchProsView';
import { SignaturePadCard } from './components/SignaturePadCard';
import { WarrantyCard } from './components/WarrantyCard';
import {
  AvailableBadge,
  Button,
  CategoryIcon,
  FavoriteButton,
  ProviderAvatar,
  RatingInline,
  StatusPill,
  WorknowLogo,
} from './components/ui';

type JobFilterTab = 'all' | 'active' | 'completed';

const ACTIVE_STATUSES: JobStatus[] = [
  'published',
  'searching',
  'candidate_pending',
  'confirmed',
  'en_route',
  'arrived',
  'in_progress',
  'awaiting_customer_approval',
];

const LIFECYCLE_STEPS: JobStatus[] = [
  'searching',
  'candidate_pending',
  'confirmed',
  'en_route',
  'in_progress',
  'completed',
];

function getLifecycleStepIndex(status: JobStatus): number {
  switch (status) {
    case 'published':
    case 'searching':
      return 0;
    case 'candidate_pending':
      return 1;
    case 'confirmed':
      return 2;
    case 'en_route':
    case 'arrived':
      return 3;
    case 'in_progress':
    case 'awaiting_customer_approval':
      return 4;
    case 'completed':
      return 5;
    default:
      return -1;
  }
}

export default function App() {
  // Persisted Auth & Onboarding
  const [authUser, setAuthUser] = useState<AuthUser | null>(() =>
    loadStored<AuthUser | null>(STORAGE_KEYS.authUser, null),
  );
  const [onboardingDone, setOnboardingDone] = useState<boolean>(() =>
    loadStored<boolean>(STORAGE_KEYS.onboardingDone, false),
  );
  const [authStage, setAuthStage] = useState<AuthStage>(() => {
    const savedUser = loadStored<AuthUser | null>(STORAGE_KEYS.authUser, null);
    if (savedUser) return 'ready';
    const done = loadStored<boolean>(STORAGE_KEYS.onboardingDone, false);
    return done ? 'auth' : 'onboarding';
  });

  // Persisted Preferences
  const [darkMode, setDarkMode] = useState<boolean>(() =>
    loadStored<boolean>(STORAGE_KEYS.darkMode, false),
  );
  const [notificationsOn, setNotificationsOn] = useState<boolean>(() =>
    loadStored<boolean>(STORAGE_KEYS.notifications, true),
  );
  const [locale, setLocale] = useState<Locale>(() => {
    const saved = localStorage.getItem(STORAGE_KEYS.locale);
    return saved === 'es' || saved === 'en' || saved === 'he' ? saved : 'es';
  });
  const [selectedCity, setSelectedCity] = useState<string>(() =>
    loadStored<string>(STORAGE_KEYS.city, CITY_OPTIONS[0].label),
  );
  const [mode, setMode] = useState<Mode>(() =>
    loadStored<Mode>(STORAGE_KEYS.mode, 'customer'),
  );

  // Ephemeral Navigation & UI State
  const [page, setPage] = useState<Page>('home');
  const [searchText, setSearchText] = useState('');
  const [toast, setToast] = useState('');
  const [heroImgFailed, setHeroImgFailed] = useState(false);

  // Persisted Marketplace Entities
  const [providers, setProviders] = useState<Provider[]>(() =>
    loadStored<Provider[]>(STORAGE_KEYS.providers, INITIAL_PROVIDERS),
  );
  const [applications, setApplications] = useState<ProviderApplication[]>(() =>
    loadStored<ProviderApplication[]>(STORAGE_KEYS.applications, INITIAL_APPLICATIONS),
  );
  const [disputes, setDisputes] = useState<DisputeRecord[]>(() =>
    loadStored<DisputeRecord[]>(STORAGE_KEYS.disputes, INITIAL_DISPUTES),
  );
  const [payments, setPayments] = useState<PaymentRecord[]>(() =>
    loadStored<PaymentRecord[]>(STORAGE_KEYS.payments, INITIAL_PAYMENTS),
  );
  const [favorites, setFavorites] = useState<string[]>(() =>
    loadStored<string[]>(STORAGE_KEYS.favorites, ['pro-1']),
  );
  const [jobs, setJobs] = useState<Job[]>(() =>
    loadStored<Job[]>(STORAGE_KEYS.jobs, INITIAL_JOBS),
  );
  const [selectedJobId, setSelectedJobId] = useState<string | null>(() => {
    const savedId = loadStored<string | null>(STORAGE_KEYS.selectedJobId, null);
    if (savedId) return savedId;
    const savedJobs = loadStored<Job[]>(STORAGE_KEYS.jobs, INITIAL_JOBS);
    return savedJobs[0]?.id ?? null;
  });
  const [messages, setMessages] = useState<ChatMessage[]>(() =>
    loadStored<ChatMessage[]>(STORAGE_KEYS.messages, []),
  );
  const [appNotifications, setAppNotifications] = useState<AppNotification[]>(() =>
    loadStored<AppNotification[]>(STORAGE_KEYS.appNotifications, INITIAL_NOTIFICATIONS),
  );
  const [blockedSlots, setBlockedSlots] = useState<string[]>(() =>
    loadStored<string[]>(STORAGE_KEYS.providerBlockedSlots, []),
  );
  const [savedAddresses, setSavedAddresses] = useState<SavedAddress[]>(() =>
    loadStored<SavedAddress[]>(STORAGE_KEYS.savedAddresses, INITIAL_ADDRESSES),
  );
  const [announcement, setAnnouncement] = useState<PlatformAnnouncement>(() =>
    loadStored<PlatformAnnouncement>(STORAGE_KEYS.announcement, INITIAL_ANNOUNCEMENT),
  );
  const [bannerDismissed, setBannerDismissed] = useState(false);

  const [selectedProId, setSelectedProId] = useState<string>(providers[0]?.id ?? 'pro-1');
  const [jobTab, setJobTab] = useState<JobFilterTab>('all');
  const [jobQuickFilter, setJobQuickFilter] = useState<'none' | 'urgent' | 'scheduled'>('none');
  const [recentlyUpdatedJobIds, setRecentlyUpdatedJobIds] = useState<Record<string, number>>({});
  const [notifOpen, setNotifOpen] = useState(false);
  const [paymentModalJob, setPaymentModalJob] = useState<Job | null>(null);
  const [receiptModalJob, setReceiptModalJob] = useState<Job | null>(null);
  const [compareIds, setCompareIds] = useState<string[]>([]);
  const [compareModalOpen, setCompareModalOpen] = useState(false);
  const [globalSearchOpen, setGlobalSearchOpen] = useState(false);
  const [pendingBundleChecklist, setPendingBundleChecklist] = useState<string[] | null>(null);
  const [resetConfirming, setResetConfirming] = useState(false);
  const [isRestoringBackup, setIsRestoringBackup] = useState(false);
  const [isPublishingJob, setIsPublishingJob] = useState(false);
  const publishTimerRef = useRef<number | null>(null);
  const importBackupRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    return () => {
      if (publishTimerRef.current !== null) window.clearTimeout(publishTimerRef.current);
    };
  }, []);

  // Sequential Acceptance Engine keyed per job
  const [acceptanceByJob, setAcceptanceByJob] = useState<Record<string, AcceptanceState>>({});
  const [secondsLeft, setSecondsLeft] = useState(120);

  // Publish job form state
  const cityObj = CITY_OPTIONS.find((c) => c.label === selectedCity) ?? CITY_OPTIONS[0];
  const districts = DISTRICTS_BY_CITY[selectedCity] ?? DISTRICTS_BY_CITY['Cusco, Perú'];
  const [categoryKey, setCategoryKey] = useState<CategoryKey>('electricity');
  const [description, setDescription] = useState(
    'Necesito revisar dos tomacorrientes en la cocina e instalar una lámpara de techo en el comedor.',
  );
  const [offerPrice, setOfferPrice] = useState('110');
  const [district, setDistrict] = useState(districts[0]);
  const [jobLocation, setJobLocation] = useState<GeoPoint>({
    latitude: cityObj.center[0],
    longitude: cityObj.center[1],
  });
  const [jobPhotos, setJobPhotos] = useState<string[]>([]);
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('yape');
  const [isUrgent, setIsUrgent] = useState(false);
  const [scheduledDate, setScheduledDate] = useState('');
  const [scheduledSlot, setScheduledSlot] = useState('');
  const [recurrence, setRecurrence] = useState<RecurrenceType>('once');
  const [preferredProviderId, setPreferredProviderId] = useState<string | null>(null);
  const [fallbackToQueue, setFallbackToQueue] = useState(true);
  const [publishConfirmed, setPublishConfirmed] = useState(false);

  const preferredProvider = useMemo(
    () => (preferredProviderId ? providers.find((p) => p.id === preferredProviderId) ?? null : null),
    [providers, preferredProviderId],
  );
  const unreadNotifCount = useMemo(
    () => appNotifications.filter((n) => !n.read).length,
    [appNotifications],
  );

  const t = (key: string) => COPY[locale][key] ?? COPY.es[key] ?? key;
  const isRtl = locale === 'he';

  const selectedPro = useMemo(
    () => providers.find((p) => p.id === selectedProId) ?? providers[0],
    [providers, selectedProId],
  );

  const activeJob = useMemo(
    () => jobs.find((j) => j.id === selectedJobId) ?? jobs[0] ?? null,
    [jobs, selectedJobId],
  );

  const activeAcceptance = activeJob ? (acceptanceByJob[activeJob.id] ?? createAcceptanceState()) : createAcceptanceState();

  const tabFilteredJobs = useMemo(() => {
    if (jobTab === 'active') return jobs.filter((j) => ACTIVE_STATUSES.includes(j.status));
    if (jobTab === 'completed') return jobs.filter((j) => j.status === 'completed' || j.status === 'cancelled');
    return jobs;
  }, [jobs, jobTab]);

  const urgentCountInTab = useMemo(
    () => tabFilteredJobs.filter((j) => j.isUrgent).length,
    [tabFilteredJobs],
  );

  const scheduledCountInTab = useMemo(
    () => tabFilteredJobs.filter((j) => Boolean(j.scheduledDate && j.scheduledSlot)).length,
    [tabFilteredJobs],
  );

  const filteredJobs = useMemo(() => {
    if (jobQuickFilter === 'urgent') return tabFilteredJobs.filter((j) => j.isUrgent);
    if (jobQuickFilter === 'scheduled') {
      return tabFilteredJobs.filter((j) => Boolean(j.scheduledDate && j.scheduledSlot));
    }
    return tabFilteredJobs;
  }, [tabFilteredJobs, jobQuickFilter]);

  const activeJobMessages = useMemo(
    () => (activeJob ? messages.filter((m) => m.jobId === activeJob.id) : []),
    [messages, activeJob],
  );

  // Persist to localStorage
  useEffect(() => {
    saveStored(STORAGE_KEYS.authUser, authUser);
  }, [authUser]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.onboardingDone, onboardingDone);
  }, [onboardingDone]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.darkMode, darkMode);
    document.documentElement.classList.toggle('dark', darkMode);
  }, [darkMode]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.notifications, notificationsOn);
  }, [notificationsOn]);
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.locale, locale);
    document.documentElement.lang = locale;
    document.documentElement.dir = isRtl ? 'rtl' : 'ltr';
  }, [locale, isRtl]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.city, selectedCity);
  }, [selectedCity]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.mode, mode);
  }, [mode]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.providers, providers);
  }, [providers]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.applications, applications);
  }, [applications]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.disputes, disputes);
  }, [disputes]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.payments, payments);
  }, [payments]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.favorites, favorites);
  }, [favorites]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.jobs, jobs);
  }, [jobs]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.selectedJobId, selectedJobId);
  }, [selectedJobId]);
  useEffect(() => {
    saveStored(STORAGE_KEYS.messages, messages);
  }, [messages]);

  useEffect(() => {
    setDistrict(districts[0]);
    setJobLocation({ latitude: cityObj.center[0], longitude: cityObj.center[1] });
  }, [selectedCity]);

  useEffect(() => {
    if (!toast) return;
    const timer = window.setTimeout(() => setToast(''), 3200);
    return () => window.clearTimeout(timer);
  }, [toast]);

  // Global search keyboard shortcut (Cmd/Ctrl + K)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        setGlobalSearchOpen((prev) => !prev);
      } else if (e.key === 'Escape') {
        setGlobalSearchOpen(false);
        setCompareModalOpen(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  const nowTimeLabel = () =>
    new Date().toLocaleTimeString(
      locale === 'he' ? 'he-IL' : locale === 'en' ? 'en-US' : 'es-PE',
      { hour: '2-digit', minute: '2-digit' },
    );

  const makeJobEvent = (label: string, kind: JobActivityEvent['kind']): JobActivityEvent => ({
    id: `ev-${Date.now()}-${Math.floor(Math.random() * 1000)}`,
    label,
    timestamp: nowTimeLabel(),
    kind,
  });

  const appendJobEvent = (
    jobId: string,
    label: string,
    kind: JobActivityEvent['kind'],
  ) => {
    const ev = makeJobEvent(label, kind);
    setJobs((prev) =>
      prev.map((j) =>
        j.id === jobId ? { ...j, activityLog: [...(j.activityLog ?? []), ev] } : j,
      ),
    );
  };

  const handleToggleCompare = (proId: string) => {
    setCompareIds((prev) => {
      if (prev.includes(proId)) return prev.filter((id) => id !== proId);
      if (prev.length >= 3) {
        setToast(t('compareMaxNote'));
        return prev;
      }
      return [...prev, proId];
    });
  };

  const handleSelectBundle = (bundle: ServiceBundle) => {
    const isLima = selectedCity.toLowerCase().includes('lima');
    setCategoryKey(bundle.categoryKey);
    setDescription(bundle.description[locale]);
    setOfferPrice(String(isLima ? bundle.limaPrice : bundle.cuscoPrice));
    setPendingBundleChecklist(bundle.checklist[locale]);
    setPreferredProviderId(null);
    setFallbackToQueue(true);
    setPublishConfirmed(false);
    setPage('create');
    setToast(`${bundle.title[locale]} • ${money(isLima ? bundle.limaPrice : bundle.cuscoPrice)}`);
  };

  const handleExportJsonBackup = () => {
    downloadJson(`worknow-peru-backup-${new Date().toISOString().slice(0, 10)}.json`, {
      version: 1,
      exportedAt: new Date().toISOString(),
      providers,
      jobs,
      payments,
      applications,
      disputes,
      favorites,
      messages,
      appNotifications,
      blockedSlots,
      savedAddresses,
      announcement,
    });
    setToast(t('backupSavedToast'));
  };

  const handleImportJsonBackup = (file: File) => {
    setIsRestoringBackup(true);
    const reader = new FileReader();
    reader.onloadend = () => {
      setIsRestoringBackup(false);
    };
    reader.onerror = () => {
      setToast(t('backupInvalidToast'));
    };
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result ?? '')) as Record<string, unknown>;
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          setToast(t('backupInvalidToast'));
          return;
        }
        let restoredAny = false;
        if (Array.isArray(parsed.providers)) {
          setProviders(parsed.providers as Provider[]);
          restoredAny = true;
        }
        if (Array.isArray(parsed.jobs)) {
          const nextJobs = parsed.jobs as Job[];
          setJobs(nextJobs);
          setSelectedJobId(nextJobs[0]?.id ?? null);
          restoredAny = true;
        }
        if (Array.isArray(parsed.payments)) {
          setPayments(parsed.payments as PaymentRecord[]);
          restoredAny = true;
        }
        if (Array.isArray(parsed.applications)) {
          setApplications(parsed.applications as ProviderApplication[]);
          restoredAny = true;
        }
        if (Array.isArray(parsed.disputes)) {
          setDisputes(parsed.disputes as DisputeRecord[]);
          restoredAny = true;
        }
        if (Array.isArray(parsed.favorites)) {
          setFavorites(parsed.favorites as string[]);
          restoredAny = true;
        }
        if (Array.isArray(parsed.messages)) {
          setMessages(parsed.messages as ChatMessage[]);
          restoredAny = true;
        }
        if (Array.isArray(parsed.appNotifications)) {
          setAppNotifications(parsed.appNotifications as AppNotification[]);
          restoredAny = true;
        }
        if (Array.isArray(parsed.blockedSlots)) {
          setBlockedSlots(parsed.blockedSlots as string[]);
          restoredAny = true;
        }
        if (Array.isArray(parsed.savedAddresses)) {
          setSavedAddresses(parsed.savedAddresses as SavedAddress[]);
          restoredAny = true;
        }
        if (parsed.announcement && typeof parsed.announcement === 'object' && !Array.isArray(parsed.announcement)) {
          setAnnouncement(parsed.announcement as PlatformAnnouncement);
          restoredAny = true;
        }
        setToast(restoredAny ? t('backupRestoredToast') : t('backupInvalidToast'));
      } catch {
        setToast(t('backupInvalidToast'));
      }
    };
    reader.readAsText(file);
  };

  const handleResetLocalData = () => {
    setProviders(INITIAL_PROVIDERS);
    setJobs(INITIAL_JOBS);
    setSelectedJobId(INITIAL_JOBS[0]?.id ?? null);
    setPayments(INITIAL_PAYMENTS);
    setApplications(INITIAL_APPLICATIONS);
    setDisputes(INITIAL_DISPUTES);
    setFavorites(['pro-1']);
    setMessages([]);
    setAppNotifications(INITIAL_NOTIFICATIONS);
    setBlockedSlots([]);
    setSavedAddresses(INITIAL_ADDRESSES);
    setAnnouncement(INITIAL_ANNOUNCEMENT);
    setCompareIds([]);
    setPendingBundleChecklist(null);
    setResetConfirming(false);
    setToast(t('dataResetToast'));
  };

  // Helper to update a single job inside jobs[] and trigger status transition flash
  const updateJob = (jobId: string, updater: (j: Job) => Job) => {
    const prevJob = jobs.find((j) => j.id === jobId);
    const nextJob = prevJob ? updater(prevJob) : null;
    const statusChanged = Boolean(prevJob && nextJob && nextJob.status !== prevJob.status);

    setJobs((prev) => prev.map((j) => (j.id === jobId ? updater(j) : j)));

    if (statusChanged) {
      setRecentlyUpdatedJobIds((prev) => ({ ...prev, [jobId]: Date.now() }));
      window.setTimeout(() => {
        setRecentlyUpdatedJobIds((prev) => {
          const copy = { ...prev };
          delete copy[jobId];
          return copy;
        });
      }, 950);
    }
  };

  // Countdown timer driven by acceptanceEngine for the selected active job
  useEffect(() => {
    if (
      !activeJob ||
      activeJob.status !== 'candidate_pending' ||
      !activeAcceptance.approvalDeadline
    ) {
      return;
    }

    const jobId = activeJob.id;
    const deadline = activeAcceptance.approvalDeadline;

    const tick = () => {
      const now = Date.now();
      const remaining = Math.max(0, Math.ceil((deadline - now) / 1000));
      setSecondsLeft(remaining);

      if (remaining === 0) {
        const res = expirePriority(activeAcceptance, now, DEFAULT_APPROVAL_WINDOW_MS);
        setAcceptanceByJob((prev) => ({ ...prev, [jobId]: res.state }));
        if (res.state.activeCandidateId) {
          const nextCand = res.state.candidates.find((c) => c.id === res.state.activeCandidateId);
          const nextPro = providers.find((p) => p.id === nextCand?.providerId) ?? null;
          updateJob(jobId, (curr) => ({ ...curr, activeProvider: nextPro }));
          setToast(t('rejectNext'));
        } else {
          updateJob(jobId, (curr) => ({ ...curr, status: 'searching', activeProvider: null }));
        }
      }
    };

    tick();
    const id = window.setInterval(tick, 1000);
    return () => window.clearInterval(id);
  }, [activeJob?.id, activeJob?.status, activeAcceptance.approvalDeadline, providers]);

  const featuredProviders = useMemo(() => {
    const q = searchText.trim().toLowerCase();
    if (!q) return providers;
    return providers.filter((p) =>
      `${p.name} ${p.trade} ${p.district} ${p.categories.join(' ')}`.toLowerCase().includes(q),
    );
  }, [providers, searchText]);

  const toggleFavorite = (id: string) => {
    setFavorites((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const openProvider = (pro: Provider) => {
    setSelectedProId(pro.id);
    setPage('providerProfile');
  };

  const pushNotification = (
    kind: NotificationKind,
    title: string,
    body: string,
    targetPage?: Page,
    jobId?: string,
  ) => {
    const time = new Date().toLocaleTimeString(
      locale === 'he' ? 'he-IL' : locale === 'en' ? 'en-US' : 'es-PE',
      { hour: '2-digit', minute: '2-digit' },
    );
    setAppNotifications((prev) => [
      {
        id: `ntf-${Date.now()}-${Math.floor(Math.random() * 999)}`,
        kind,
        title,
        body,
        createdAt: time,
        read: false,
        targetPage,
        jobId,
      },
      ...prev,
    ]);
  };

  useEffect(() => {
    saveStored(STORAGE_KEYS.appNotifications, appNotifications);
  }, [appNotifications]);

  useEffect(() => {
    saveStored(STORAGE_KEYS.providerBlockedSlots, blockedSlots);
  }, [blockedSlots]);

  useEffect(() => {
    saveStored(STORAGE_KEYS.savedAddresses, savedAddresses);
  }, [savedAddresses]);

  useEffect(() => {
    saveStored(STORAGE_KEYS.announcement, announcement);
  }, [announcement]);

  const handleToggleBlockedSlot = (slotKey: string) => {
    setBlockedSlots((prev) =>
      prev.includes(slotKey) ? prev.filter((k) => k !== slotKey) : [...prev, slotKey],
    );
  };

  const handleUpdateProviderProfile = (providerId: string, patch: Partial<Provider>) => {
    setProviders((prev) => prev.map((p) => (p.id === providerId ? { ...p, ...patch } : p)));
    setToast(t('profileUpdatedToast'));
  };

  const handleAddAddress = (addr: Omit<SavedAddress, 'id'>) => {
    setSavedAddresses((prev) => [{ ...addr, id: `addr-${Date.now()}` }, ...prev]);
  };

  const handleDeleteAddress = (id: string) => {
    setSavedAddresses((prev) => prev.filter((a) => a.id !== id));
  };

  const handleSaveAnnouncement = (next: PlatformAnnouncement) => {
    setAnnouncement(next);
    setBannerDismissed(false);
    setToast(next.enabled ? t('announcementActive') : t('announcementHidden'));
  };

  const handlePublishJob = (e: React.FormEvent) => {
    e.preventDefault();
    if (isPublishingJob) return;
    setIsPublishingJob(true);
    const catObj = CATEGORIES.find((c) => c.key === categoryKey) ?? CATEGORIES[0];
    const parsedPrice = Math.max(20, Number(offerPrice) || 120);
    const directPro = preferredProvider;

    const created: Job = {
      id: `WN-${Math.floor(10000 + Math.random() * 89999)}`,
      title: `${catObj.name[locale]} — ${district.split(',')[0]}`,
      description: description.trim() || catObj.helper[locale],
      category: catObj.name[locale],
      categoryKey,
      price: parsedPrice,
      city: selectedCity,
      district,
      addressLine: district,
      location: jobLocation,
      photos: jobPhotos.length > 0 ? [...jobPhotos] : undefined,
      paymentMethod,
      isUrgent,
      status: directPro ? 'candidate_pending' : 'searching',
      activeProvider: directPro ?? null,
      isDirectHire: Boolean(directPro),
      fallbackToQueue: Boolean(directPro && fallbackToQueue),
      scheduledDate: scheduledDate || undefined,
      scheduledSlot: scheduledSlot || undefined,
      recurrence,
      checklist: pendingBundleChecklist
        ? pendingBundleChecklist.map((label, idx) => ({
            id: `ck-${Date.now()}-${idx}`,
            label,
            done: false,
          }))
        : buildChecklistForCategory(categoryKey, locale),
      completionPhotos: [],
      warrantyDays: 14,
      safetyPin: generateSafetyPin(),
      pinVerified: false,
      createdAt: nowTimeLabel(),
      activityLog: [
        makeJobEvent(
          directPro
            ? `${t('timelineCreated')} → ${directPro.name}`
            : t('timelineCreated'),
          'created',
        ),
      ],
      cashReported: false,
      paymentRecorded: false,
      rated: false,
    };

    setJobs((prev) => [created, ...prev]);
    setSelectedJobId(created.id);
    if (directPro) {
      const state = claimPriority(
        createAcceptanceState(),
        directPro.id,
        Date.now(),
        DEFAULT_APPROVAL_WINDOW_MS,
      ).state;
      setAcceptanceByJob((prev) => ({ ...prev, [created.id]: state }));
      pushNotification(
        'job',
        `${t('directHireBadge')}: ${directPro.name}`,
        `${created.title} • ${money(created.price)}`,
        'job',
        created.id,
      );
    } else {
      setAcceptanceByJob((prev) => ({ ...prev, [created.id]: createAcceptanceState() }));
      pushNotification(
        'job',
        t('publishSuccessTitle'),
        `${created.title} • ${money(created.price)}`,
        'job',
        created.id,
      );
    }
    publishTimerRef.current = window.setTimeout(() => {
      setIsPublishingJob(false);
      setJobPhotos([]);
      setIsUrgent(false);
      setPendingBundleChecklist(null);
      setPreferredProviderId(null);
      setPublishConfirmed(true);
    }, 350);
  };

  const handleConfirmQrPayment = (job: Job, method: PaymentMethod, refCode: string) => {
    updateJob(job.id, (j) => ({
      ...j,
      paymentMethod: method,
      paymentRecorded: true,
      paymentRef: refCode,
    }));
    setPayments((prev) => [
      {
        id: `pay-${Date.now()}`,
        jobId: job.id,
        jobTitle: job.title,
        method,
        status: 'approved',
        grossAmount: job.price,
        platformFee: Number((job.price * 0.1).toFixed(2)),
        referenceCode: refCode,
        createdAt: new Date().toISOString().slice(0, 10),
      },
      ...prev,
    ]);
    pushNotification(
      'payment',
      `${t('paymentRecorded')} (${method.toUpperCase()})`,
      `${job.title} • ${money(job.price)} • ${refCode}`,
      'job',
      job.id,
    );
    appendJobEvent(job.id, `${t('timelinePaid')} (${method.toUpperCase()} • ${refCode})`, 'payment');
    setPaymentModalJob(null);
    setToast(`${t('paymentRecorded')} • ${refCode}`);
  };

  const handleProviderAcceptInbox = (target: Job) => {
    const activePro = providers[0];
    updateJob(target.id, (j) => ({
      ...j,
      status: 'confirmed',
      activeProvider: j.activeProvider ?? activePro,
    }));
    pushNotification(
      'job',
      t('statusConfirmed'),
      `${target.title} — ${activePro.name}`,
      'job',
      target.id,
    );
    setToast(t('statusConfirmed'));
  };

  const handleProviderDeclineInbox = (target: Job) => {
    if (target.isDirectHire && target.fallbackToQueue) {
      updateJob(target.id, (j) => ({
        ...j,
        status: 'searching',
        activeProvider: null,
        isDirectHire: false,
      }));
      pushNotification(
        'job',
        t('statusSearch'),
        t('directHireFallbackDone'),
        'job',
        target.id,
      );
      setToast(t('directHireFallbackDone'));
      return;
    }
    updateJob(target.id, (j) => ({ ...j, status: 'cancelled' }));
    setToast(t('statusCancelled'));
  };

  const handleToggleProviderAvailability = () => {
    const activePro = providers[0];
    setProviders((prev) =>
      prev.map((p) => (p.id === activePro.id ? { ...p, acceptingJobs: !p.acceptingJobs } : p)),
    );
  };

  const handleTakePriority = (target: Job) => {
    if (target.status !== 'searching') return;
    const verified = providers.filter((p) => p.approvalState === 'verified');
    if (verified.length === 0) return;

    const now = Date.now();
    let state = createAcceptanceState();
    for (let i = 0; i < verified.length; i += 1) {
      state = claimPriority(state, verified[i].id, now + i, DEFAULT_APPROVAL_WINDOW_MS).state;
    }
    const activeCand = state.candidates.find((c) => c.id === state.activeCandidateId);
    const activePro = verified.find((p) => p.id === activeCand?.providerId) ?? verified[0];

    setAcceptanceByJob((prev) => ({ ...prev, [target.id]: state }));
    setSecondsLeft(120);
    updateJob(target.id, (j) => ({ ...j, status: 'candidate_pending', activeProvider: activePro }));
  };

  const handleApproveCandidate = (target: Job) => {
    const acc = acceptanceByJob[target.id];
    if (!acc?.activeCandidateId || !target.activeProvider) return;
    const res = approvePriority(acc, acc.activeCandidateId, Date.now());
    setAcceptanceByJob((prev) => ({ ...prev, [target.id]: res.state }));
    updateJob(target.id, (j) => ({ ...j, status: 'confirmed' }));
    setToast(t('statusConfirmed'));
  };

  const handleRejectCandidate = (target: Job) => {
    const acc = acceptanceByJob[target.id];
    if (!acc?.activeCandidateId) return;
    const res = rejectPriority(acc, acc.activeCandidateId, Date.now(), DEFAULT_APPROVAL_WINDOW_MS);
    setAcceptanceByJob((prev) => ({ ...prev, [target.id]: res.state }));
    if (res.state.activeCandidateId) {
      const nextCand = res.state.candidates.find((c) => c.id === res.state.activeCandidateId);
      const nextPro = providers.find((p) => p.id === nextCand?.providerId) ?? null;
      setSecondsLeft(120);
      updateJob(target.id, (j) => ({ ...j, activeProvider: nextPro }));
    } else {
      updateJob(target.id, (j) => ({ ...j, status: 'searching', activeProvider: null }));
    }
  };

  const handleAdvanceStatus = (target: Job) => {
    const map: Partial<Record<JobStatus, JobStatus>> = {
      confirmed: 'en_route',
      en_route: 'arrived',
      arrived: 'in_progress',
      in_progress: 'awaiting_customer_approval',
    };
    const next = map[target.status];
    if (next) {
      updateJob(target.id, (j) => ({ ...j, status: next }));
      appendJobEvent(
        target.id,
        next === 'en_route'
          ? t('onTheWay')
          : next === 'arrived'
            ? t('arrived')
            : next === 'in_progress'
              ? t('startJob')
              : t('finishJob'),
        'status',
      );
    }
  };

  const handleCancelJob = (target: Job) => {
    updateJob(target.id, (j) => ({ ...j, status: 'cancelled' }));
    setToast(t('statusCancelled'));
  };

  const handleRecordPayment = (target: Job) => {
    if (target.status !== 'completed') return;
    if (target.paymentMethod === 'cash') {
      if (mode === 'customer' && !target.cashReported) {
        updateJob(target.id, (j) => ({ ...j, cashReported: true }));
        setToast(t('waitingCashConfirm'));
        return;
      }
      if (mode === 'provider' && target.cashReported && !target.paymentRecorded) {
        updateJob(target.id, (j) => ({ ...j, paymentRecorded: true }));
        setPayments((prev) => [
          {
            id: `pay-${Date.now()}`,
            jobId: target.id,
            jobTitle: target.title,
            method: 'cash',
            status: 'cash_confirmed',
            grossAmount: target.price,
            platformFee: Number((target.price * 0.1).toFixed(2)),
            createdAt: new Date().toISOString().slice(0, 10),
          },
          ...prev,
        ]);
        appendJobEvent(target.id, `${t('timelinePaid')} (CASH)`, 'payment');
        setToast(t('paymentRecorded'));
      }
      return;
    }
    if (mode === 'customer' && !target.paymentRecorded) {
      updateJob(target.id, (j) => ({ ...j, paymentRecorded: true }));
      setPayments((prev) => [
        {
          id: `pay-${Date.now()}`,
          jobId: target.id,
          jobTitle: target.title,
          method: 'digital',
          status: 'approved',
          grossAmount: target.price,
          platformFee: Number((target.price * 0.1).toFixed(2)),
          createdAt: new Date().toISOString().slice(0, 10),
        },
        ...prev,
      ]);
      appendJobEvent(target.id, `${t('timelinePaid')} (DIGITAL)`, 'payment');
      setToast(t('paymentRecorded'));
    }
  };

  const handleSubmitReview = (rating: number, comment: string, photoUrls: string[]) => {
    const targetId = activeJob?.activeProvider?.id ?? selectedPro.id;
    setProviders((prev) =>
      prev.map((p) => {
        if (p.id !== targetId) return p;
        const newCount = p.reviewCount + 1;
        const newAvg = Number(((p.rating * p.reviewCount + rating) / newCount).toFixed(1));
        return {
          ...p,
          rating: newAvg,
          reviewCount: newCount,
          reviews: [
            {
              id: `rv-${Date.now()}`,
              author: authUser?.name || t('customer'),
              dateLabel: locale === 'he' ? 'היום' : locale === 'en' ? 'Today' : 'Hoy',
              rating,
              comment:
                comment ||
                (locale === 'he'
                  ? 'שירות מצוין ומקצועי.'
                  : locale === 'en'
                    ? 'Excellent service.'
                    : 'Excelente servicio.'),
              photoUrls: photoUrls.length > 0 ? photoUrls : undefined,
            },
            ...p.reviews,
          ],
        };
      }),
    );
    if (activeJob) {
      updateJob(activeJob.id, (j) => ({ ...j, rated: true }));
      appendJobEvent(activeJob.id, `${rating}★ ${t('reviews')}`, 'rating');
    }
    setToast(t('reviewThanks'));
  };

  const handleSendMessage = (payload: {
    body: string;
    imageUrl?: string;
    offerAmount?: number;
  }) => {
    if (!activeJob) return;
    const senderRole = mode === 'provider' ? 'provider' : 'customer';
    const newMsg: ChatMessage = {
      id: `msg-${Date.now()}`,
      jobId: activeJob.id,
      senderRole,
      senderName:
        senderRole === 'provider'
          ? activeJob.activeProvider?.name ?? t('provider')
          : authUser?.name || t('customer'),
      body: payload.body,
      imageUrl: payload.imageUrl,
      offerAmount: payload.offerAmount,
      offerStatus: payload.offerAmount ? 'pending' : undefined,
      createdAt: new Date().toLocaleTimeString(
        locale === 'he' ? 'he-IL' : locale === 'en' ? 'en-US' : 'es-PE',
        { hour: '2-digit', minute: '2-digit' },
      ),
    };
    setMessages((prev) => [...prev, newMsg]);
    if (payload.offerAmount) {
      pushNotification(
        'message',
        `${t('offerLabel')}: ${money(payload.offerAmount)}`,
        activeJob.title,
        'chat',
        activeJob.id,
      );
    }
  };

  const handleRespondOffer = (messageId: string, action: 'accepted' | 'rejected') => {
    const targetMsg = messages.find((m) => m.id === messageId);
    if (!targetMsg || !targetMsg.offerAmount) return;
    setMessages((prev) =>
      prev.map((m) => (m.id === messageId ? { ...m, offerStatus: action } : m)),
    );
    if (action === 'accepted') {
      updateJob(targetMsg.jobId, (j) => ({ ...j, price: targetMsg.offerAmount! }));
      const msgText = `${t('offerUpdatedJob')} ${money(targetMsg.offerAmount)}`;
      setToast(msgText);
      pushNotification('job', t('offerAccepted'), msgText, 'chat', targetMsg.jobId);
    } else {
      setToast(t('offerRejected'));
    }
  };

  const handleVerifyArrivalPin = (target: Job, enteredPin: string): boolean => {
    const expected = target.safetyPin ?? '4821';
    if (enteredPin === expected) {
      updateJob(target.id, (j) => ({ ...j, pinVerified: true }));
      appendJobEvent(target.id, t('timelinePinVerified'), 'pin');
      setToast(t('pinVerifiedBadge'));
      return true;
    }
    return false;
  };

  const handleToggleChecklistItem = (jobId: string, itemId: string) => {
    updateJob(jobId, (j) => {
      const base =
        j.checklist && j.checklist.length > 0
          ? j.checklist
          : buildChecklistForCategory(j.categoryKey, locale);
      return {
        ...j,
        checklist: base.map((item) =>
          item.id === itemId ? { ...item, done: !item.done } : item,
        ),
      };
    });
  };

  const handleAddChecklistItem = (jobId: string, label: string) => {
    updateJob(jobId, (j) => {
      const base =
        j.checklist && j.checklist.length > 0
          ? j.checklist
          : buildChecklistForCategory(j.categoryKey, locale);
      return {
        ...j,
        checklist: [...base, { id: `ck-${Date.now()}`, label, done: false }],
      };
    });
  };

  const handleChangeProofPhotos = (jobId: string, photos: string[]) => {
    updateJob(jobId, (j) => ({ ...j, completionPhotos: photos }));
  };

  const handleAddExtraItem = (jobId: string, label: string, qty: number, unitPrice: number) => {
    updateJob(jobId, (j) => ({
      ...j,
      extraItems: [
        ...(j.extraItems ?? []),
        {
          id: `ext-${Date.now()}`,
          label,
          qty,
          unitPrice,
          status: 'pending',
          createdAt: new Date().toLocaleTimeString(
            locale === 'he' ? 'he-IL' : locale === 'en' ? 'en-US' : 'es-PE',
            { hour: '2-digit', minute: '2-digit' },
          ),
        },
      ],
    }));
    const jobObj = jobs.find((j) => j.id === jobId);
    pushNotification(
      'job',
      t('extraItemsTitle'),
      `${label} (${qty} × ${money(unitPrice)}) — ${jobObj?.title ?? jobId}`,
      'job',
      jobId,
    );
  };

  const handleRespondExtraItem = (
    jobId: string,
    itemId: string,
    decision: 'approved' | 'rejected',
  ) => {
    const jobObj = jobs.find((j) => j.id === jobId);
    const targetItem = jobObj?.extraItems?.find((i) => i.id === itemId);
    if (!targetItem) return;
    const delta = targetItem.qty * targetItem.unitPrice;
    updateJob(jobId, (j) => ({
      ...j,
      price: decision === 'approved' ? j.price + delta : j.price,
      extraItems: (j.extraItems ?? []).map((i) =>
        i.id === itemId ? { ...i, status: decision } : i,
      ),
    }));
    if (decision === 'approved') {
      appendJobEvent(jobId, `${t('extraApproved')}: ${targetItem.label} (+${money(delta)})`, 'extra');
    }
    setToast(
      decision === 'approved'
        ? `${t('extraApproved')}: +${money(delta)}`
        : t('extraRejected'),
    );
  };

  const handleRequestNearbyQuotes = (target: Job) => {
    const providerQuoteNotes: Record<Locale, string[]> = {
      es: [
        'Incluye revisión técnica completa y garantía de 14 días.',
        'Atención rápida hoy mismo con herramientas profesionales.',
        'Tarifa cerrada sin cobros ocultos; pago por Yape/Plin.',
      ],
      en: [
        'Includes full technical check and 14-day warranty.',
        'Same-day fast service with pro-grade tools.',
        'Flat rate with zero hidden fees; Yape/Plin accepted.',
      ],
      he: [
        'כולל בדיקה טכנית מלאה ואחריות ל-14 יום.',
        'הגעה מהירה היום עם ציוד מקצועי מלא.',
        'מחיר סופי ללא הפתעות; תשלום ב-Yape/Plin.',
      ],
    };
    const pool = [...providers].sort((a, b) =>
      a.categoryKey === target.categoryKey ? -1 : b.categoryKey === target.categoryKey ? 1 : 0,
    );
    const chosen = pool.slice(0, 3);
    const multipliers = [0.92, 1.0, 1.12];
    const generated: JobQuote[] = chosen.map((pro, idx) => ({
      id: `qt-${Date.now()}-${idx}`,
      providerId: pro.id,
      providerName: pro.name,
      trade: pro.trade,
      rating: pro.rating,
      reviewCount: pro.reviewCount,
      verified: pro.verified,
      price: Math.max(40, Math.round((target.price * multipliers[idx]) / 5) * 5),
      eta: pro.eta,
      note: providerQuoteNotes[locale][idx] ?? providerQuoteNotes.es[idx],
      createdAt: nowTimeLabel(),
      status: 'pending',
    }));
    updateJob(target.id, (j) => ({ ...j, quotes: generated }));
    appendJobEvent(target.id, `${generated.length} ${t('quotesTitle').toLowerCase()}`, 'quote');
  };

  const handleAcceptQuote = (target: Job, quote: JobQuote) => {
    const matchedPro = providers.find((p) => p.id === quote.providerId) ?? providers[0];
    updateJob(target.id, (j) => ({
      ...j,
      price: quote.price,
      activeProvider: matchedPro,
      status: 'confirmed',
      quotes: (j.quotes ?? []).map((q) => ({
        ...q,
        status: q.id === quote.id ? 'accepted' : 'declined',
      })),
    }));
    appendJobEvent(
      target.id,
      `${t('quoteStatusAccepted')}: ${quote.providerName} (${money(quote.price)})`,
      'quote',
    );
    pushNotification(
      'job',
      t('quoteAcceptedToast'),
      `${quote.providerName} • ${money(quote.price)}`,
      'job',
      target.id,
    );
    setToast(`${t('quoteAcceptedToast')} • ${quote.providerName}`);
  };

  const handleSubmitProviderQuote = (
    target: Job,
    price: number,
    eta: string,
    note: string,
  ) => {
    const pro = providers[0];
    const nextQuote: JobQuote = {
      id: `qt-${Date.now()}`,
      providerId: pro.id,
      providerName: pro.name,
      trade: pro.trade,
      rating: pro.rating,
      reviewCount: pro.reviewCount,
      verified: pro.verified,
      price,
      eta,
      note: note || t('quoteNotePlaceholder'),
      createdAt: nowTimeLabel(),
      status: 'pending',
    };
    updateJob(target.id, (j) => ({
      ...j,
      quotes: [nextQuote, ...(j.quotes ?? []).filter((q) => q.providerId !== pro.id)],
    }));
    appendJobEvent(target.id, `${pro.name} — ${money(price)}`, 'quote');
    pushNotification('job', t('quotesTitle'), `${pro.name} • ${money(price)}`, 'job', target.id);
    setToast(t('quoteSentToast'));
  };

  const handleSaveSignature = (jobId: string, signature: JobSignature) => {
    updateJob(jobId, (j) => ({ ...j, customerSignature: signature }));
    appendJobEvent(jobId, `${t('signatureSavedBadge')} — ${signature.signerName}`, 'signature');
    setToast(t('signatureSavedToast'));
  };

  const handleBookAgain = (source: Job) => {
    setCategoryKey(source.categoryKey);
    setDescription(source.description);
    setOfferPrice(String(source.price));
    setDistrict(source.district);
    setPaymentMethod(source.paymentMethod);
    setRecurrence(source.recurrence ?? 'once');
    setPreferredProviderId(source.activeProvider?.id ?? null);
    setFallbackToQueue(true);
    setPublishConfirmed(false);
    setPage('create');
    setToast(`${t('bookAgain')}: ${source.title}`);
  };

  const handleClaimWarranty = (source: Job) => {
    const newDispute: DisputeRecord = {
      id: `DSP-${Math.floor(200 + Math.random() * 799)}`,
      bookingId: source.id,
      jobTitle: `${t('warrantyTitle')} — ${source.title}`,
      partyLabel: `${t('customer')}: ${authUser?.name || t('customer')}`,
      categoryLabel: source.category,
      reason: 'quality',
      description: t('warrantyCoverage'),
      status: 'open',
      openedByRole: 'customer',
      createdAt: new Date().toISOString().slice(0, 10),
    };
    setDisputes((prev) => [newDispute, ...prev]);
    setToast(t('reportSuccess'));
    setPage('disputes');
  };

  const handleSubmitDispute = (input: {
    bookingId: string;
    jobTitle: string;
    reason: DisputeReason;
    description: string;
  }) => {
    const matchedJob = jobs.find((j) => j.id === input.bookingId);
    setDisputes((prev) => [
      {
        id: `DSP-${Math.floor(105 + Math.random() * 800)}`,
        bookingId: input.bookingId,
        jobTitle: input.jobTitle,
        partyLabel: `${t(mode === 'provider' ? 'provider' : 'customer')}`,
        categoryLabel: matchedJob?.category ?? 'Servicio',
        reason: input.reason,
        description: input.description,
        status: 'open',
        openedByRole: mode === 'provider' ? 'provider' : 'customer',
        createdAt: new Date().toISOString().slice(0, 10),
      },
      ...prev,
    ]);
  };

  const handleProviderApplicationSubmitted = (app: ProviderApplication) => {
    setApplications((prev) => [app, ...prev]);
    setToast(t('applicationSentTitle'));
  };

  const handleReviewApplication = (id: string, approve: boolean) => {
    const app = applications.find((a) => a.id === id);
    setApplications((prev) =>
      prev.map((a) => (a.id === id ? { ...a, status: approve ? 'approved' : 'rejected' } : a)),
    );
    if (approve && app && !providers.some((p) => p.id === app.providerId)) {
      const initials = app.fullName
        .split(' ')
        .map((w) => w[0])
        .join('')
        .slice(0, 2)
        .toUpperCase();
      const offset = (providers.length % 5) * 0.006 + 0.004;
      setProviders((prev) => [
        {
          id: app.providerId,
          name: app.fullName,
          trade: app.specialty,
          rating: 5.0,
          reviewCount: 0,
          jobs: 0,
          satisfaction: 100,
          experienceYears: app.experienceYears || 3,
          distance: '2.0 km',
          distanceKm: 2.0,
          eta: '18 min',
          verified: true,
          initials,
          tint: '#FFEDD5',
          avatarUrl: app.avatarUrl,
          city: app.city || selectedCity,
          district: app.zone.split(',')[0],
          bio: app.bio,
          categories: app.categories,
          categoryKey: app.categoryKey || 'electricity',
          coordinates: {
            latitude: CUSCO_CENTER[0] + offset,
            longitude: CUSCO_CENTER[1] - offset,
          },
          limaCoordinates: {
            latitude: LIMA_CENTER[0] + offset,
            longitude: LIMA_CENTER[1] - offset,
          },
          acceptingJobs: true,
          approvalState: 'verified',
          portfolio: [],
          reviews: [],
        },
        ...prev,
      ]);
      setToast(t('approved'));
    }
  };

  const handleSetProviderState = (id: string, state: 'verified' | 'suspended') => {
    setProviders((prev) =>
      prev.map((p) =>
        p.id === id ? { ...p, approvalState: state, verified: state === 'verified' } : p,
      ),
    );
  };

  const handleUpdateDispute = (id: string, status: DisputeStatus) => {
    setDisputes((prev) => prev.map((d) => (d.id === id ? { ...d, status } : d)));
  };

  const switchRole = (next: Mode) => {
    setMode(next);
    setPublishConfirmed(false);
    setPage('home');
  };

  // ==================== ONBOARDING / AUTH GATE ====================
  if (authStage !== 'ready') {
    return (
      <OnboardingAuth
        stage={authStage}
        locale={locale}
        onLocaleChange={setLocale}
        onGoToAuth={() => {
          setOnboardingDone(true);
          setAuthStage('auth');
        }}
        onBackToOnboarding={() => setAuthStage('onboarding')}
        onAuthenticated={(user) => {
          setAuthUser(user);
          setOnboardingDone(true);
          setAuthStage('ready');
          setPage('home');
        }}
      />
    );
  }

  const bottomNav: Array<{ key: Page; label: string; icon: typeof Home }> = [
    { key: 'home', label: t('home'), icon: Home },
    { key: 'job', label: t('jobs'), icon: Briefcase },
    { key: 'search', label: t('searchNav'), icon: Search },
    { key: 'settings', label: t('profile'), icon: User },
  ];

  // ==================== HOME VIEW ====================
  const renderHome = () => {
    if (mode === 'admin') {
      return (
        <AdminDashboard
          locale={locale}
          providers={providers}
          applications={applications}
          disputes={disputes}
          payments={payments}
          jobs={jobs}
          activeJobsCount={jobs.filter((j) => ACTIVE_STATUSES.includes(j.status)).length}
          announcement={announcement}
          onSaveAnnouncement={handleSaveAnnouncement}
          onReviewApplication={handleReviewApplication}
          onSetProviderState={handleSetProviderState}
          onUpdateDispute={handleUpdateDispute}
        />
      );
    }

    if (mode === 'provider') {
      return (
        <ProviderDashboard
          locale={locale}
          provider={providers[0]}
          jobs={jobs}
          payments={payments}
          onToggleAvailability={handleToggleProviderAvailability}
          onAcceptJob={handleProviderAcceptInbox}
          onDeclineJob={handleProviderDeclineInbox}
          onOpenJob={(id) => {
            setSelectedJobId(id);
            setPage('job');
          }}
          onOpenReceipt={(job) => setReceiptModalJob(job)}
          blockedSlots={blockedSlots}
          onToggleBlockedSlot={handleToggleBlockedSlot}
          onUpdateProvider={handleUpdateProviderProfile}
        />
      );
    }

    const activeCount = jobs.filter((j) => ACTIVE_STATUSES.includes(j.status)).length;
    const featuredBannerJob =
      jobs.find((j) => ACTIVE_STATUSES.includes(j.status)) ?? jobs[0] ?? null;

    return (
      <div className="flex flex-col gap-6">
        {/* Curved Peruvian Teal Hero Header */}
        <div className="relative">
          <section className="rounded-[24px] bg-[var(--wn-primary-container)] text-white pt-5 pb-10 px-5 sm:px-7 shadow-[var(--wn-shadow-md)] overflow-hidden">
            <div className="flex items-center justify-between gap-2 mb-5">
              <button
                type="button"
                onClick={() =>
                  setSelectedCity((curr) =>
                    curr === CITY_OPTIONS[0].label ? CITY_OPTIONS[1].label : CITY_OPTIONS[0].label,
                  )
                }
                className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-full bg-[var(--wn-primary)]/60 text-white text-xs font-semibold hover:bg-[var(--wn-primary)] transition cursor-pointer"
              >
                <MapPin className="w-4 h-4 fill-current" />
                <span>{selectedCity}</span>
                <ChevronDown className="w-3.5 h-3.5" />
              </button>

              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => setGlobalSearchOpen(true)}
                  aria-label={t('globalSearchPlaceholder')}
                  className="h-10 px-3 rounded-full bg-white/20 text-white text-xs font-semibold inline-flex items-center gap-1.5 hover:bg-white/30 transition cursor-pointer"
                >
                  <Search className="w-4 h-4" />
                  <span className="hidden sm:inline">{t('globalSearchShortcut')}</span>
                </button>
                <button
                  type="button"
                  onClick={() => setNotifOpen(true)}
                  aria-label={t('notifications')}
                  className="relative w-10 h-10 rounded-full bg-white/20 inline-flex items-center justify-center hover:bg-white/30 transition cursor-pointer"
                >
                  <Bell className="w-5 h-5 fill-current" />
                  {unreadNotifCount > 0 && (
                    <span className="absolute -top-0.5 -end-0.5 min-w-[18px] h-[18px] px-1 rounded-full bg-[#F59E0B] text-[#181C1C] text-[10px] font-bold flex items-center justify-center tabular-nums ring-2 ring-[var(--wn-primary-container)]">
                      {unreadNotifCount}
                    </span>
                  )}
                </button>
              </div>
            </div>

            <div className="grid grid-cols-12 items-center gap-3 pb-2">
              <div className="col-span-7 sm:col-span-8 space-y-2">
                <h1 className="font-display text-[26px] sm:text-[36px] font-bold leading-[1.12] tracking-tight text-white">
                  {t('heroTitle')}
                </h1>
                <p className="text-[14px] sm:text-[16px] text-[#FFEDD5]">{t('heroSubtitle')}</p>
              </div>
              <div className="col-span-5 sm:col-span-4 flex justify-end">
                {!heroImgFailed ? (
                  <img
                    src={HERO_ELECTRICIAN_URL}
                    alt="Profesional WORKNOW Perú"
                    onError={() => setHeroImgFailed(true)}
                    className="w-28 h-28 sm:w-36 sm:h-36 object-cover rounded-[16px] border border-white/25 shadow-[var(--wn-shadow-md)]"
                  />
                ) : (
                  <div className="w-28 h-28 sm:w-36 sm:h-36 rounded-[16px] bg-white/15 border border-white/25 flex items-center justify-center">
                    <Wrench className="w-12 h-12 text-[#FFEDD5]" />
                  </div>
                )}
              </div>
            </div>
          </section>

          {/* Floating Pill Search Bar */}
          <div className="px-3 sm:px-6 -mt-6 relative z-10">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                setPage('search');
              }}
              className="w-full max-w-2xl mx-auto flex items-center rounded-full bg-[var(--wn-surface)] px-5 py-3 shadow-[var(--wn-shadow-md)] border border-[var(--wn-outline-variant)]/30 focus-within:ring-2 focus-within:ring-[var(--wn-primary)]"
            >
              <input
                type="search"
                value={searchText}
                onChange={(e) => setSearchText(e.target.value)}
                placeholder={t('searchPlaceholder')}
                className="flex-1 bg-transparent border-0 p-0 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-none"
              />
              <button
                type="submit"
                aria-label={t('searchNav')}
                className="w-8 h-8 rounded-full inline-flex items-center justify-center text-[var(--wn-primary)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
              >
                <Search className="w-5 h-5" />
              </button>
            </form>
          </div>
        </div>

        {/* 3-Column Quick Action Grid */}
        <section className="grid grid-cols-3 gap-3 items-stretch">
          <button
            type="button"
            onClick={() => {
              setPublishConfirmed(false);
              setPage('create');
            }}
            className="rounded-[16px] bg-[var(--wn-surface)] p-3.5 sm:p-4 shadow-[var(--wn-shadow-sm)] border border-[var(--wn-outline-variant)]/40 flex flex-col items-center justify-center text-center gap-2 hover:bg-[var(--wn-surface-low)] active:scale-[0.98] transition cursor-pointer"
          >
            <span className="w-10 h-10 rounded-[12px] bg-[var(--wn-secondary-container)]/70 flex items-center justify-center text-[var(--wn-primary)]">
              <Briefcase className="w-5 h-5" />
            </span>
            <span className="text-xs font-semibold text-[var(--wn-ink)] leading-snug">
              {t('publishJob')}
            </span>
          </button>

          <button
            type="button"
            onClick={() => setPage('search')}
            className="rounded-[16px] bg-[var(--wn-surface)] p-3.5 sm:p-4 shadow-[var(--wn-shadow-sm)] border border-[var(--wn-outline-variant)]/40 flex flex-col items-center justify-center text-center gap-2 hover:bg-[var(--wn-surface-low)] active:scale-[0.98] transition cursor-pointer"
          >
            <span className="w-10 h-10 rounded-[12px] bg-[var(--wn-secondary-container)]/70 flex items-center justify-center text-[var(--wn-primary)]">
              <Users className="w-5 h-5" />
            </span>
            <span className="text-xs font-semibold text-[var(--wn-ink)] leading-snug">
              {t('searchPros')}
            </span>
          </button>

          <button
            type="button"
            onClick={() => setPage('job')}
            className="rounded-[16px] bg-[var(--wn-surface)] p-3.5 sm:p-4 shadow-[var(--wn-shadow-sm)] border border-[var(--wn-outline-variant)]/40 flex flex-col items-center justify-center text-center gap-2 hover:bg-[var(--wn-surface-low)] active:scale-[0.98] transition cursor-pointer relative"
          >
            <span className="w-10 h-10 rounded-[12px] bg-[var(--wn-secondary-container)]/70 flex items-center justify-center text-[var(--wn-primary)]">
              <ClipboardList className="w-5 h-5" />
            </span>
            <span className="text-xs font-semibold text-[var(--wn-ink)] leading-snug">
              {t('myJobs')}
            </span>
            {activeCount > 0 && (
              <span className="absolute top-2 end-2 min-w-[20px] h-5 px-1.5 rounded-full bg-[var(--wn-primary)] text-[var(--wn-on-primary)] text-[10px] font-bold flex items-center justify-center tabular-nums">
                {activeCount}
              </span>
            )}
          </button>
        </section>

        {/* Active Job Banner */}
        {featuredBannerJob && (
          <button
            type="button"
            onClick={() => {
              setSelectedJobId(featuredBannerJob.id);
              setPage('job');
            }}
            className="w-full rounded-[16px] bg-[var(--wn-secondary-container)]/45 border border-[var(--wn-primary)]/25 p-4 flex items-center justify-between gap-3 text-start hover:bg-[var(--wn-secondary-container)]/65 transition cursor-pointer"
          >
            <div className="min-w-0 space-y-1">
              <div className="flex flex-wrap items-center gap-2">
                <StatusPill status={featuredBannerJob.status} locale={locale} />
                {featuredBannerJob.isUrgent && (
                  <span className="rounded-full bg-[var(--wn-tertiary-container)]/15 text-[var(--wn-tertiary)] px-2 py-0.5 text-[10px] font-bold">
                    {t('urgentBadge')}
                  </span>
                )}
                <span className="font-mono-num text-[11px] text-[var(--wn-ink-variant)]">
                  {featuredBannerJob.id}
                </span>
              </div>
              <div className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                {featuredBannerJob.title}
              </div>
            </div>
            <ChevronRight
              className={`w-5 h-5 text-[var(--wn-primary)] shrink-0 ${isRtl ? 'rotate-180' : ''}`}
            />
          </button>
        )}

        {/* Categorías strip */}
        <section className="space-y-3">
          <div className="flex items-baseline justify-between gap-2">
            <h2 className="font-display text-[18px] font-semibold text-[var(--wn-ink)]">
              {t('categories')}
            </h2>
            <button
              type="button"
              onClick={() => setPage('categories')}
              className="inline-flex items-center gap-0.5 text-xs font-semibold text-[var(--wn-primary)] hover:underline cursor-pointer"
            >
              <span>{t('viewAll')}</span>
              <ChevronRight className={`w-4 h-4 ${isRtl ? 'rotate-180' : ''}`} />
            </button>
          </div>
          <div className="grid grid-cols-3 sm:grid-cols-6 gap-2.5">
            {CATEGORIES.map((cat) => (
              <button
                key={cat.key}
                type="button"
                onClick={() => {
                  setCategoryKey(cat.key);
                  setPublishConfirmed(false);
                  setPage('create');
                }}
                className="rounded-[14px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-3 flex flex-col items-center gap-1.5 text-center shadow-[var(--wn-shadow-sm)] hover:border-[var(--wn-primary)]/50 transition cursor-pointer"
              >
                <span className="text-[var(--wn-primary)]">
                  <CategoryIcon categoryKey={cat.key} className="w-5 h-5" />
                </span>
                <span className="text-[11px] font-semibold text-[var(--wn-ink)] truncate w-full">
                  {cat.name[locale]}
                </span>
              </button>
            ))}
          </div>
        </section>

        {/* One-Tap Service Bundles */}
        <section className="space-y-3">
          <div className="space-y-0.5">
            <h2 className="font-display text-[18px] font-semibold text-[var(--wn-ink)] flex items-center gap-2">
              <Package className="w-4 h-4 text-[var(--wn-primary)]" />
              <span>{t('bundlesTitle')}</span>
            </h2>
            <p className="text-xs text-[var(--wn-ink-variant)]">{t('bundlesSub')}</p>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            {SERVICE_BUNDLES.map((bundle) => {
              const bundlePrice = selectedCity.toLowerCase().includes('lima')
                ? bundle.limaPrice
                : bundle.cuscoPrice;
              return (
                <div
                  key={bundle.id}
                  className="rounded-[16px] bg-[var(--wn-surface)] p-4 border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-sm)] flex flex-col justify-between gap-3"
                >
                  <div className="space-y-1.5">
                    <div className="flex items-start justify-between gap-2">
                      <h3 className="font-semibold text-[15px] text-[var(--wn-ink)]">
                        {bundle.title[locale]}
                      </h3>
                      <span className="font-mono-num text-sm font-bold text-[var(--wn-primary)] shrink-0">
                        {money(bundlePrice)}
                      </span>
                    </div>
                    <p className="text-xs text-[var(--wn-ink-variant)] leading-relaxed">
                      {bundle.description[locale]}
                    </p>
                  </div>
                  <div className="flex items-center justify-between gap-2 pt-1">
                    <span className="inline-flex items-center gap-1 rounded-full bg-[var(--wn-surface-low)] px-2.5 py-0.5 text-[11px] font-semibold text-[var(--wn-ink-variant)]">
                      <Clock className="w-3 h-3" />
                      {bundle.durationLabel}
                    </span>
                    <Button size="sm" variant="soft" onClick={() => handleSelectBundle(bundle)}>
                      {t('bundleUseBtn')}
                    </Button>
                  </div>
                </div>
              );
            })}
          </div>
        </section>

        {/* Profesionales Destacados */}
        <section className="space-y-3">
          <div className="flex items-baseline justify-between gap-2">
            <h2 className="font-display text-[18px] font-semibold text-[var(--wn-ink)]">
              {t('featuredPros')}
            </h2>
            <div className="flex items-center gap-3">
              {favorites.length > 0 && (
                <button
                  type="button"
                  onClick={() => setPage('favorites')}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--wn-ink-variant)] hover:text-[var(--wn-primary)] cursor-pointer"
                >
                  <Heart className="w-3.5 h-3.5 fill-current text-[var(--wn-primary)]" />
                  <span className="tabular-nums">{favorites.length}</span>
                </button>
              )}
              <button
                type="button"
                onClick={() => setPage('search')}
                className="inline-flex items-center gap-0.5 text-xs font-semibold text-[var(--wn-primary)] hover:underline cursor-pointer"
              >
                <span>{t('viewAll')}</span>
                <ChevronRight className={`w-4 h-4 ${isRtl ? 'rotate-180' : ''}`} />
              </button>
            </div>
          </div>

          <div className="grid gap-3 md:grid-cols-2">
            {featuredProviders.map((pro) => {
              const fav = favorites.includes(pro.id);
              return (
                <article
                  key={pro.id}
                  onClick={() => openProvider(pro)}
                  className="rounded-[16px] bg-[var(--wn-surface)] p-4 shadow-[var(--wn-shadow-sm)] border border-[var(--wn-outline-variant)]/40 flex items-start gap-3.5 hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
                >
                  <ProviderAvatar provider={pro} size={56} />
                  <div className="flex-1 min-w-0 space-y-1.5">
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <h3 className="font-semibold text-[16px] text-[var(--wn-ink)] truncate">
                          {pro.name}
                        </h3>
                        <p className="text-xs text-[var(--wn-ink-variant)] truncate">
                          {pro.trade} • {pro.distance}
                        </p>
                      </div>
                      <FavoriteButton
                        active={fav}
                        label={pro.name}
                        onClick={(e) => {
                          e.stopPropagation();
                          toggleFavorite(pro.id);
                        }}
                      />
                    </div>
                    <div className="flex items-center justify-between gap-2 pt-0.5">
                      <RatingInline
                        rating={pro.rating}
                        count={pro.reviewCount}
                        reviewsLabel={t('reviews')}
                      />
                      <AvailableBadge label={t('available')} />
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        </section>

        {/* Provider Onboarding Banner */}
        <section className="rounded-[18px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 sm:p-5 flex flex-wrap items-center justify-between gap-4 shadow-[var(--wn-shadow-sm)]">
          <div className="flex items-center gap-3.5 min-w-0">
            <div className="w-11 h-11 rounded-[12px] bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] flex items-center justify-center shrink-0">
              <HardHat className="w-6 h-6" />
            </div>
            <div className="min-w-0">
              <h3 className="font-semibold text-[15px] text-[var(--wn-ink)]">
                {t('becomeProvider')}
              </h3>
              <p className="text-xs text-[var(--wn-ink-variant)] truncate">
                {t('onboardingSubtitle')}
              </p>
            </div>
          </div>
          <Button size="sm" variant="soft" onClick={() => setPage('providerRegister')}>
            {t('proOnboardingTitle')}
          </Button>
        </section>
      </div>
    );
  };

  // ==================== PUBLISH JOB VIEW ====================
  const renderCreate = () => {
    if (publishConfirmed) {
      return (
        <div className="max-w-md mx-auto rounded-[24px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-8 shadow-[var(--wn-shadow-md)] text-center space-y-4 my-6">
          <div className="w-16 h-16 rounded-full bg-[var(--wn-success-container)] text-[var(--wn-success)] flex items-center justify-center mx-auto">
            <CheckCircle2 className="w-9 h-9" />
          </div>
          <h1 className="font-display text-[24px] font-bold text-[var(--wn-ink)]">
            {t('publishSuccessTitle')}
          </h1>
          <p className="text-sm text-[var(--wn-ink-variant)] leading-relaxed">
            {t('publishSuccessSub')}
          </p>
          <div className="space-y-2.5 pt-2">
            <Button
              size="lg"
              className="w-full"
              onClick={() => {
                setPublishConfirmed(false);
                setPage('job');
              }}
            >
              {t('viewMyJobs')}
            </Button>
            <Button
              size="lg"
              variant="secondary"
              className="w-full"
              onClick={() => {
                setPublishConfirmed(false);
                setPage('home');
              }}
            >
              {t('backHome')}
            </Button>
          </div>
        </div>
      );
    }

    return (
      <form onSubmit={handlePublishJob} className="max-w-xl mx-auto space-y-5">
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setPage('home')}
            aria-label={t('back')}
            className="w-9 h-9 rounded-full inline-flex items-center justify-center text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
          >
            <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
          </button>
          <h1 className="font-display text-[22px] font-bold text-[var(--wn-ink)]">
            {t('publishJob')}
          </h1>
        </div>

        {/* Direct Hire Pinned Provider Card */}
        {preferredProvider && (
          <div className="rounded-[16px] bg-[var(--wn-secondary-container)]/50 border border-[var(--wn-primary)]/35 p-4 space-y-3">
            <div className="flex items-center justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <ProviderAvatar provider={preferredProvider} size={46} showVerified />
                <div className="min-w-0">
                  <div className="text-[11px] font-bold uppercase tracking-wide text-[var(--wn-primary)]">
                    {t('directHireFor')}
                  </div>
                  <div className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                    {preferredProvider.name}
                  </div>
                  <div className="text-xs text-[var(--wn-ink-variant)] truncate">
                    {preferredProvider.trade}
                  </div>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setPreferredProviderId(null)}
                aria-label={t('removeDirectHire')}
                className="inline-flex items-center gap-1 text-xs font-semibold text-[var(--wn-ink-variant)] hover:text-[var(--wn-primary)] cursor-pointer shrink-0"
              >
                <X className="w-4 h-4" />
                <span>{t('removeDirectHire')}</span>
              </button>
            </div>
            <label className="flex items-center justify-between gap-3 pt-2 border-t border-[var(--wn-primary)]/15 cursor-pointer">
              <span className="text-xs font-medium text-[var(--wn-ink)]">
                {t('openQueueFallback')}
              </span>
              <input
                type="checkbox"
                checked={fallbackToQueue}
                onChange={(e) => setFallbackToQueue(e.target.checked)}
                className="w-4 h-4 accent-[#C2410C] cursor-pointer"
              />
            </label>
          </div>
        )}

        {/* Category */}
        <div className="space-y-2">
          <label className="text-[15px] font-semibold text-[var(--wn-ink)]">
            {t('whatDoYouNeed')}
          </label>
          <div className="relative">
            <span className="absolute start-3.5 top-1/2 -translate-y-1/2 text-[var(--wn-primary)] pointer-events-none">
              <CategoryIcon categoryKey={categoryKey} className="w-5 h-5" />
            </span>
            <select
              value={categoryKey}
              onChange={(e) => setCategoryKey(e.target.value as CategoryKey)}
              className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 ps-11 pe-4 text-sm text-[var(--wn-ink)] shadow-[var(--wn-shadow-sm)] focus:outline-2 focus:outline-[var(--wn-primary)]"
            >
              {CATEGORIES.map((c) => (
                <option key={c.key} value={c.key}>
                  {c.name[locale]}
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* Description */}
        <div className="space-y-2">
          <label className="text-[15px] font-semibold text-[var(--wn-ink)]">
            {t('jobDescription')}
          </label>
          <textarea
            rows={4}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder={t('jobDescHint')}
            className="w-full rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 p-3.5 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] shadow-[var(--wn-shadow-sm)] focus:outline-2 focus:outline-[var(--wn-primary)]"
          />
        </div>

        {/* Saved Address Quick-Fill Chips */}
        {savedAddresses.length > 0 && (
          <div className="space-y-2">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-semibold text-[var(--wn-ink-variant)]">
                {t('useSavedAddress')}
              </span>
              <button
                type="button"
                onClick={() => setPage('addresses')}
                className="text-[11px] font-semibold text-[var(--wn-primary)] hover:underline cursor-pointer"
              >
                {t('addressBookTitle')}
              </button>
            </div>
            <div className="flex flex-wrap gap-2">
              {savedAddresses.map((addr) => {
                const active = district === addr.district && selectedCity === addr.city;
                return (
                  <button
                    key={addr.id}
                    type="button"
                    onClick={() => {
                      setSelectedCity(addr.city);
                      setDistrict(addr.district);
                      if (addr.accessNote) {
                        setDescription((prev) =>
                          prev.includes(addr.accessNote!) ? prev : `${prev}\n(${addr.accessNote})`,
                        );
                      }
                    }}
                    className={`rounded-full px-3 py-1.5 text-xs font-semibold border transition cursor-pointer inline-flex items-center gap-1.5 ${
                      active
                        ? 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] border-[var(--wn-primary)]'
                        : 'bg-[var(--wn-surface)] text-[var(--wn-ink)] border-[var(--wn-outline-variant)]/50 hover:bg-[var(--wn-surface-low)]'
                    }`}
                  >
                    <MapPin className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
                    <span>{addr.label}</span>
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {/* District & Offer */}
        <div className="grid gap-4 sm:grid-cols-[1.3fr_0.7fr]">
          <div className="space-y-2">
            <label className="text-[15px] font-semibold text-[var(--wn-ink)]">
              {t('location')}
            </label>
            <div className="relative">
              <MapPin className="w-4 h-4 text-[var(--wn-primary)] absolute start-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <select
                value={district}
                onChange={(e) => setDistrict(e.target.value)}
                className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 ps-10 pe-4 text-sm text-[var(--wn-ink)] shadow-[var(--wn-shadow-sm)]"
              >
                {districts.map((d) => (
                  <option key={d} value={d}>
                    {d}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="space-y-2">
            <label className="text-[15px] font-semibold text-[var(--wn-ink)]">
              {t('yourOffer')}
            </label>
            <input
              type="number"
              min="20"
              value={offerPrice}
              onChange={(e) => setOfferPrice(e.target.value)}
              className="w-full min-h-[48px] rounded-[12px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/70 px-3.5 font-mono-num text-sm font-semibold text-[var(--wn-ink)] shadow-[var(--wn-shadow-sm)]"
            />
          </div>
        </div>

        {/* Cusco & Lima Typical Price Guide */}
        {(() => {
          const cityGuide = PRICE_GUIDE[selectedCity] ?? PRICE_GUIDE['Cusco, Perú'];
          const raw = cityGuide[categoryKey] ?? cityGuide.electricity;
          const mult = isUrgent ? 1.25 : 1;
          const low = Math.round((raw.min * mult) / 5) * 5;
          const mid = Math.round((raw.typical * mult) / 5) * 5;
          const high = Math.round((raw.max * mult) / 5) * 5;
          const tiers = [
            { label: t('priceGuideLow'), value: low },
            { label: t('priceGuideMid'), value: mid },
            { label: t('priceGuideHigh'), value: high },
          ];
          return (
            <div className="rounded-[16px] bg-[var(--wn-secondary-container)]/40 border border-[var(--wn-primary)]/20 p-4 space-y-2.5">
              <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                <span className="font-bold text-[var(--wn-primary)]">
                  {t('priceGuideTitle')} {selectedCity.split(',')[0]}: {money(low)} – {money(high)}
                </span>
                {isUrgent && (
                  <span className="rounded-full bg-[var(--wn-tertiary-container)]/15 text-[var(--wn-tertiary)] px-2 py-0.5 text-[10px] font-bold">
                    {t('priceGuideUrgentNote')}
                  </span>
                )}
              </div>
              <div className="grid grid-cols-3 gap-2">
                {tiers.map((tier) => {
                  const active = Number(offerPrice) === tier.value;
                  return (
                    <button
                      key={tier.label}
                      type="button"
                      onClick={() => setOfferPrice(String(tier.value))}
                      className={`rounded-[12px] py-2 px-2 text-center border transition cursor-pointer ${
                        active
                          ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)] border-[var(--wn-primary)]'
                          : 'bg-[var(--wn-surface)] text-[var(--wn-ink)] border-[var(--wn-outline-variant)]/40 hover:border-[var(--wn-primary)]/50'
                      }`}
                    >
                      <div className={`text-[10px] font-semibold ${active ? 'text-white/85' : 'text-[var(--wn-ink-variant)]'}`}>
                        {tier.label}
                      </div>
                      <div className="font-mono-num text-sm font-bold">{money(tier.value)}</div>
                    </button>
                  );
                })}
              </div>
            </div>
          );
        })()}

        {/* Interactive Date & Time Slot Scheduling Calendar */}
        <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/50 p-4 shadow-[var(--wn-shadow-sm)] space-y-3">
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-[15px] font-semibold text-[var(--wn-ink)]">
              {t('scheduleTitle')}
            </h2>
            {scheduledDate && scheduledSlot && (
              <span className="rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] px-2.5 py-0.5 text-[11px] font-mono-num font-bold">
                {scheduledDate.slice(5)} · {scheduledSlot}
              </span>
            )}
          </div>
          <SchedulePicker
            mode="booking"
            locale={locale}
            blockedSlots={blockedSlots}
            selectedDate={scheduledDate}
            selectedSlot={scheduledSlot}
            onSelect={(dateIso, slot) => {
              setScheduledDate(dateIso);
              setScheduledSlot(slot);
            }}
          />

          {/* Recurring Service Plan Selector */}
          <div className="pt-2 border-t border-[var(--wn-outline-variant)]/30 space-y-2">
            <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--wn-ink-variant)]">
              <Repeat className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
              <span>{t('recurrenceTitle')}</span>
            </div>
            <div className="grid grid-cols-4 gap-1.5">
              {(
                [
                  { id: 'once', label: t('recOnce') },
                  { id: 'weekly', label: t('recWeekly') },
                  { id: 'biweekly', label: t('recBiweekly') },
                  { id: 'monthly', label: t('recMonthly') },
                ] as const
              ).map((opt) => {
                const active = recurrence === opt.id;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => setRecurrence(opt.id)}
                    className={`rounded-full py-1.5 px-2 text-[11px] font-semibold border transition cursor-pointer ${
                      active
                        ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)] border-[var(--wn-primary)]'
                        : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink)] border-[var(--wn-outline-variant)]/40 hover:bg-[var(--wn-surface-mid)]'
                    }`}
                  >
                    {opt.label}
                  </button>
                );
              })}
            </div>
          </div>
        </section>

        {/* Live Map Pinning */}
        <LocationPicker
          key={selectedCity}
          locale={locale}
          center={cityObj.center}
          value={jobLocation}
          onChange={setJobLocation}
        />

        {/* Real Photo Picker */}
        <PhotoPicker
          locale={locale}
          photos={jobPhotos}
          onChange={setJobPhotos}
          label={t('photosOptional')}
          maxCount={4}
        />

        {/* Urgent Toggle */}
        <label className="flex items-center justify-between gap-3 rounded-[14px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/50 px-4 py-3 cursor-pointer shadow-[var(--wn-shadow-sm)]">
          <span className="text-sm font-semibold text-[var(--wn-ink)]">{t('urgentToggle')}</span>
          <input
            type="checkbox"
            checked={isUrgent}
            onChange={(e) => setIsUrgent(e.target.checked)}
            className="w-5 h-5 accent-[#C2410C] cursor-pointer"
          />
        </label>

        {/* Payment method toggle: Cash, Yape, Plin */}
        <div className="grid grid-cols-3 gap-2">
          {(['yape', 'plin', 'cash'] as PaymentMethod[]).map((m) => {
            const active = paymentMethod === m;
            const activeClass =
              m === 'yape'
                ? 'border-[#742384] bg-[#742384]/10 text-[#742384]'
                : m === 'plin'
                  ? 'border-[#008C9E] bg-[#008C9E]/10 text-[#008C9E]'
                  : 'border-[var(--wn-primary)] bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)]';
            return (
              <button
                key={m}
                type="button"
                onClick={() => setPaymentMethod(m)}
                className={`min-h-[44px] rounded-[12px] border text-xs font-bold transition cursor-pointer ${
                  active
                    ? activeClass
                    : 'border-[var(--wn-outline-variant)]/50 bg-[var(--wn-surface)] text-[var(--wn-ink)]'
                }`}
              >
                {t(m)}
              </button>
            );
          })}
        </div>

        {/* Cash Payment Note Banner */}
        {paymentMethod === 'cash' && (
          <div className="rounded-[12px] bg-[var(--wn-secondary-container)]/45 border border-[var(--wn-outline-variant)]/40 p-3.5 flex items-center gap-3">
            <Banknote className="w-5 h-5 text-[var(--wn-primary)] shrink-0" />
            <p className="text-xs text-[var(--wn-ink)] leading-relaxed">{t('cashNote')}</p>
          </div>
        )}

        <Button type="submit" size="lg" loading={isPublishingJob} className="w-full">
          {t('publishJob')}
        </Button>
      </form>
    );
  };

  // ==================== MULTI-JOB QUEUE & LIFECYCLE VIEW ====================
  const renderJob = () => {
    return (
      <div className="space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h1 className="font-display text-[22px] font-bold text-[var(--wn-ink)]">
            {t('myJobs')}
          </h1>
          <Button
            size="sm"
            onClick={() => {
              setPublishConfirmed(false);
              setPage('create');
            }}
          >
            <Plus className="w-4 h-4" />
            <span>{t('newJobBtn')}</span>
          </Button>
        </div>

        {/* Filter Tabs + Quick-Filter Toggles (Urgent / Scheduled) */}
        <div className="flex flex-wrap items-center justify-between gap-2.5">
          <div className="flex flex-wrap gap-2">
            {(
              [
                ['all', t('tabAll'), jobs.length],
                ['active', t('tabActive'), jobs.filter((j) => ACTIVE_STATUSES.includes(j.status)).length],
                [
                  'completed',
                  t('tabCompleted'),
                  jobs.filter((j) => j.status === 'completed' || j.status === 'cancelled').length,
                ],
              ] as Array<[JobFilterTab, string, number]>
            ).map(([tabKey, label, count]) => (
              <button
                key={tabKey}
                type="button"
                onClick={() => setJobTab(tabKey)}
                className={`px-4 py-1.5 rounded-full text-xs font-semibold transition cursor-pointer inline-flex items-center gap-1.5 ${
                  jobTab === tabKey
                    ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                    : 'bg-[var(--wn-surface)] text-[var(--wn-ink-variant)] border border-[var(--wn-outline-variant)]/50 hover:bg-[var(--wn-surface-low)]'
                }`}
              >
                <span>{label}</span>
                <span className="tabular-nums opacity-80">({count})</span>
              </button>
            ))}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              aria-pressed={jobQuickFilter === 'urgent'}
              onClick={() =>
                setJobQuickFilter((prev) => (prev === 'urgent' ? 'none' : 'urgent'))
              }
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold transition cursor-pointer inline-flex items-center gap-1.5 border ${
                jobQuickFilter === 'urgent'
                  ? 'bg-[var(--wn-tertiary-container)] text-white border-[var(--wn-tertiary-container)] shadow-[var(--wn-shadow-sm)]'
                  : 'bg-[var(--wn-surface)] text-[var(--wn-tertiary)] border-[var(--wn-tertiary)]/35 hover:bg-[var(--wn-tertiary-container)]/10'
              }`}
            >
              <Zap className="w-3.5 h-3.5" />
              <span>{t('urgentBadge')}</span>
              <span className="tabular-nums opacity-85">({urgentCountInTab})</span>
            </button>

            <button
              type="button"
              aria-pressed={jobQuickFilter === 'scheduled'}
              onClick={() =>
                setJobQuickFilter((prev) => (prev === 'scheduled' ? 'none' : 'scheduled'))
              }
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold transition cursor-pointer inline-flex items-center gap-1.5 border ${
                jobQuickFilter === 'scheduled'
                  ? 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] border-[var(--wn-primary)] shadow-[var(--wn-shadow-sm)]'
                  : 'bg-[var(--wn-surface)] text-[var(--wn-primary)] border-[var(--wn-primary)]/30 hover:bg-[var(--wn-secondary-container)]/50'
              }`}
            >
              <Calendar className="w-3.5 h-3.5" />
              <span>{t('filterScheduledOnly')}</span>
              <span className="tabular-nums opacity-85">({scheduledCountInTab})</span>
            </button>
          </div>
        </div>

        {filteredJobs.length === 0 ? (
          <div className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-10 text-center space-y-4 shadow-[var(--wn-shadow-sm)]">
            <Briefcase className="w-10 h-10 text-[var(--wn-ink-subtle)] mx-auto" />
            <p className="text-sm text-[var(--wn-ink-variant)]">{t('noJob')}</p>
            <div className="flex flex-wrap items-center justify-center gap-2">
              {jobQuickFilter !== 'none' && (
                <Button variant="secondary" onClick={() => setJobQuickFilter('none')}>
                  {t('clearQuickFilter')}
                </Button>
              )}
              <Button
                onClick={() => {
                  setPublishConfirmed(false);
                  setPage('create');
                }}
              >
                {t('publishJob')}
              </Button>
            </div>
          </div>
        ) : (
          <div className="grid gap-5 lg:grid-cols-[0.85fr_1.15fr] items-start">
            {/* Job Queue List */}
            <div className="space-y-3">
              {filteredJobs.map((item) => {
                const selected = item.id === activeJob?.id;
                const flashStamp = recentlyUpdatedJobIds[item.id];
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setSelectedJobId(item.id)}
                    className={`w-full rounded-[16px] p-4 border text-start transition-all duration-300 ease-out cursor-pointer shadow-[var(--wn-shadow-sm)] flex gap-3 hover:-translate-y-0.5 ${
                      flashStamp ? 'wn-card-flash' : ''
                    } ${
                      selected
                        ? 'border-[var(--wn-primary)] bg-[var(--wn-secondary-container)]/35 shadow-[var(--wn-shadow-md)]'
                        : 'border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface)] hover:bg-[var(--wn-surface-low)]'
                    }`}
                  >
                    {item.photos && item.photos[0] && (
                      <img
                        src={item.photos[0]}
                        alt=""
                        className="w-14 h-14 rounded-[10px] object-cover shrink-0 border border-[var(--wn-outline-variant)]/40"
                      />
                    )}
                    <div className="flex-1 min-w-0 space-y-1.5">
                      <div className="flex flex-wrap items-center justify-between gap-2">
                        <StatusPill
                          status={item.status}
                          locale={locale}
                          pulseLive={selected || Boolean(flashStamp)}
                        />
                        <span className="font-mono-num text-sm font-bold text-[var(--wn-primary)]">
                          {money(item.price)}
                        </span>
                      </div>
                      <div className="font-semibold text-sm text-[var(--wn-ink)] truncate">
                        {item.title}
                      </div>
                      <div className="flex flex-wrap items-center gap-2 text-[11px] text-[var(--wn-ink-variant)]">
                        <span className="font-mono-num">{item.id}</span>
                        <span>• {item.createdAt}</span>
                        {item.isUrgent && (
                          <span className="rounded-full bg-[var(--wn-tertiary-container)]/15 text-[var(--wn-tertiary)] px-2 py-0.5 font-bold">
                            {t('urgentBadge')}
                          </span>
                        )}
                        {item.rated && (
                          <span className="rounded-full bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-2 py-0.5 font-bold">
                            {t('ratedBadge')}
                          </span>
                        )}
                      </div>
                    </div>
                  </button>
                );
              })}
            </div>

            {/* Selected Job Detail Pane */}
            {activeJob && (
              <div key={activeJob.id} className="space-y-4 wn-stage-enter">
                <div className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-5 shadow-[var(--wn-shadow-sm)] space-y-4 transition-all duration-300 ease-out">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="space-y-1 min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <StatusPill status={activeJob.status} locale={locale} pulseLive />
                        {activeJob.isUrgent && (
                          <span className="rounded-full bg-[var(--wn-tertiary-container)]/15 text-[var(--wn-tertiary)] px-2.5 py-0.5 text-[11px] font-bold">
                            {t('urgentBadge')}
                          </span>
                        )}
                        {activeJob.scheduledDate && activeJob.scheduledSlot && (
                          <span className="rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] px-2.5 py-0.5 text-[11px] font-mono-num font-bold">
                            {activeJob.scheduledDate.slice(5)} · {activeJob.scheduledSlot}
                          </span>
                        )}
                        {activeJob.recurrence && activeJob.recurrence !== 'once' && (
                          <span className="inline-flex items-center gap-1 rounded-full bg-[var(--wn-surface-mid)] text-[var(--wn-primary)] px-2.5 py-0.5 text-[11px] font-bold">
                            <Repeat className="w-3 h-3" />
                            <span>
                              {activeJob.recurrence === 'weekly'
                                ? t('recWeekly')
                                : activeJob.recurrence === 'biweekly'
                                  ? t('recBiweekly')
                                  : t('recMonthly')}
                            </span>
                          </span>
                        )}
                        <span className="font-mono-num text-xs text-[var(--wn-ink-variant)]">
                          {activeJob.id}
                        </span>
                      </div>
                      <h2 className="font-display text-[20px] font-bold text-[var(--wn-ink)]">
                        {activeJob.title}
                      </h2>
                      <p className="text-sm text-[var(--wn-ink-variant)]">{activeJob.description}</p>
                      <p className="text-xs text-[var(--wn-ink-variant)] inline-flex items-center gap-1 pt-0.5">
                        <MapPin className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
                        <span>{activeJob.addressLine || activeJob.district}</span>
                      </p>
                    </div>
                    <div className="font-mono-num text-[22px] font-bold text-[var(--wn-primary)]">
                      {money(activeJob.price)}
                    </div>
                  </div>

                  {/* Smooth Lifecycle Progress Stepper */}
                  {activeJob.status !== 'cancelled' && (() => {
                    const currentIdx = getLifecycleStepIndex(activeJob.status);
                    const pct =
                      currentIdx <= 0
                        ? 8
                        : Math.round((currentIdx / (LIFECYCLE_STEPS.length - 1)) * 100);
                    return (
                      <div className="pt-1 space-y-2">
                        <div className="h-1.5 w-full rounded-full bg-[var(--wn-surface-mid)] overflow-hidden">
                          <div
                            className={`h-full rounded-full transition-all duration-500 ease-out ${
                              activeJob.status === 'completed'
                                ? 'bg-[var(--wn-success)]'
                                : 'bg-[var(--wn-primary)]'
                            }`}
                            style={{ width: `${pct}%` }}
                          />
                        </div>
                        <div className="flex items-center justify-between px-0.5">
                          {LIFECYCLE_STEPS.map((stepStatus, idx) => {
                            const reached = currentIdx >= idx;
                            const current = currentIdx === idx;
                            return (
                              <span
                                key={stepStatus}
                                className="relative flex items-center justify-center"
                              >
                                {current && activeJob.status !== 'completed' && (
                                  <span
                                    aria-hidden="true"
                                    className="wn-dot-ping absolute h-2.5 w-2.5 rounded-full bg-[var(--wn-primary)]"
                                  />
                                )}
                                <span
                                  className={`relative h-2.5 w-2.5 rounded-full transition-all duration-300 ease-out ${
                                    activeJob.status === 'completed'
                                      ? 'bg-[var(--wn-success)] scale-110'
                                      : reached
                                        ? 'bg-[var(--wn-primary)] scale-110'
                                        : 'bg-[var(--wn-outline-variant)]/60 scale-90'
                                  }`}
                                />
                              </span>
                            );
                          })}
                        </div>
                      </div>
                    );
                  })()}

                  {activeJob.photos && activeJob.photos.length > 0 && (
                    <div className="flex flex-wrap gap-2">
                      {activeJob.photos.map((url, idx) => (
                        <img
                          key={`${activeJob.id}-p-${idx}`}
                          src={url}
                          alt=""
                          className="w-20 h-20 rounded-[12px] object-cover border border-[var(--wn-outline-variant)]/50"
                        />
                      ))}
                    </div>
                  )}

                  <div className="flex flex-wrap gap-2 pt-3 border-t border-[var(--wn-outline-variant)]/30">
                    <Button
                      size="sm"
                      variant={mode === 'customer' ? 'primary' : 'secondary'}
                      onClick={() => setMode('customer')}
                    >
                      {t('customer')}
                    </Button>
                    <Button
                      size="sm"
                      variant={mode === 'provider' ? 'primary' : 'secondary'}
                      onClick={() => setMode('provider')}
                    >
                      {t('provider')}
                    </Button>
                    <Button size="sm" variant="ghost" onClick={() => setPage('chat')}>
                      <MessageSquare className="w-4 h-4" />
                      <span>
                        {t('chat')}
                        {activeJobMessages.length > 0 ? ` (${activeJobMessages.length})` : ''}
                      </span>
                    </Button>
                    <Button size="sm" variant="ghost" onClick={() => setPage('disputes')}>
                      <span>{t('disputes')}</span>
                    </Button>
                    {ACTIVE_STATUSES.includes(activeJob.status) && mode === 'customer' && (
                      <Button
                        size="sm"
                        variant="ghost"
                        className="text-[var(--wn-error)]"
                        onClick={() => handleCancelJob(activeJob)}
                      >
                        <XCircle className="w-4 h-4" />
                        <span>{t('cancelJob')}</span>
                      </Button>
                    )}
                  </div>
                </div>

                {/* Searching */}
                {activeJob.status === 'searching' && (
                  <div
                    key={`${activeJob.id}-searching`}
                    className="wn-stage-enter rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-6 shadow-[var(--wn-shadow-sm)] space-y-4"
                  >
                    <div className="flex items-center gap-3">
                      <span className="relative flex h-6 w-6 items-center justify-center">
                        <span className="wn-dot-ping absolute h-4 w-4 rounded-full bg-[var(--wn-primary)]/40" />
                        <Clock className="relative w-6 h-6 text-[var(--wn-primary)]" />
                      </span>
                      <h3 className="font-display text-[17px] font-semibold text-[var(--wn-ink)]">
                        {t('waiting')}
                      </h3>
                    </div>
                    {mode === 'provider' ? (
                      <Button
                        size="lg"
                        className="w-full"
                        onClick={() => handleTakePriority(activeJob)}
                      >
                        {t('takeJob')}
                      </Button>
                    ) : (
                      <Button variant="soft" onClick={() => setMode('provider')}>
                        {t('provider')} → {t('takeJob')}
                      </Button>
                    )}
                  </div>
                )}

                {/* Customer Multi-Quote Bidding */}
                <JobQuotesCard
                  job={activeJob}
                  mode={mode}
                  locale={locale}
                  onRequestQuotes={handleRequestNearbyQuotes}
                  onAcceptQuote={handleAcceptQuote}
                  onSubmitProviderQuote={handleSubmitProviderQuote}
                />

                {/* Candidate Pending */}
                {activeJob.status === 'candidate_pending' && activeJob.activeProvider && (
                  <div
                    key={`${activeJob.id}-candidate-${activeJob.activeProvider.id}`}
                    className="wn-stage-enter rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-primary)]/40 p-6 shadow-[var(--wn-shadow-md)] space-y-4"
                  >
                    <div className="flex items-center justify-between gap-3">
                      <h3 className="font-display text-[17px] font-bold text-[var(--wn-ink)]">
                        {t('candidate')}
                      </h3>
                      <span className="wn-badge-live-warm font-mono-num rounded-full bg-[var(--wn-tertiary-container)]/15 text-[var(--wn-tertiary)] px-3 py-1 text-sm font-semibold">
                        {timeLabel(secondsLeft)}
                      </span>
                    </div>

                    <div className="flex items-center gap-3.5 rounded-[14px] bg-[var(--wn-surface-low)] p-3.5">
                      <ProviderAvatar provider={activeJob.activeProvider} size={56} />
                      <div className="min-w-0">
                        <div className="font-semibold text-[16px] text-[var(--wn-ink)]">
                          {activeJob.activeProvider.name}
                        </div>
                        <div className="text-xs text-[var(--wn-ink-variant)]">
                          {activeJob.activeProvider.trade}
                        </div>
                        <RatingInline
                          rating={activeJob.activeProvider.rating}
                          count={activeJob.activeProvider.reviewCount}
                          reviewsLabel={t('reviews')}
                        />
                      </div>
                    </div>

                    {mode === 'customer' ? (
                      <div className="flex flex-col sm:flex-row gap-2.5">
                        <Button
                          size="lg"
                          className="flex-1"
                          onClick={() => handleApproveCandidate(activeJob)}
                        >
                          {t('confirmPro')}
                        </Button>
                        <Button
                          size="lg"
                          variant="secondary"
                          onClick={() => handleRejectCandidate(activeJob)}
                        >
                          {t('rejectNext')}
                        </Button>
                      </div>
                    ) : (
                      <p className="text-sm text-[var(--wn-ink-variant)]">{t('waitingApproval')}</p>
                    )}
                  </div>
                )}

                {/* Active booking */}
                {[
                  'confirmed',
                  'en_route',
                  'arrived',
                  'in_progress',
                  'awaiting_customer_approval',
                ].includes(activeJob.status) && (
                  <div
                    key={`${activeJob.id}-${activeJob.status}`}
                    className="wn-stage-enter rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-6 shadow-[var(--wn-shadow-sm)] space-y-4"
                  >
                    {activeJob.activeProvider && (
                      <div className="flex items-center gap-3.5">
                        <ProviderAvatar
                          provider={activeJob.activeProvider}
                          size={50}
                          showVerified
                        />
                        <div>
                          <div className="font-semibold text-[var(--wn-ink)]">
                            {activeJob.activeProvider.name}
                          </div>
                          <div className="text-xs text-[var(--wn-ink-variant)]">
                            {activeJob.district} • {activeJob.activeProvider.eta}
                          </div>
                        </div>
                      </div>
                    )}

                    <LiveTrackingMap job={activeJob} locale={locale} />

                    <SafetyPinCard
                      job={activeJob}
                      mode={mode}
                      locale={locale}
                      onVerifyPin={(pin) => handleVerifyArrivalPin(activeJob, pin)}
                    />

                    <JobChecklistCard
                      job={
                        activeJob.checklist && activeJob.checklist.length > 0
                          ? activeJob
                          : {
                              ...activeJob,
                              checklist: buildChecklistForCategory(activeJob.categoryKey, locale),
                            }
                      }
                      mode={mode}
                      locale={locale}
                      onToggleItem={(itemId) => handleToggleChecklistItem(activeJob.id, itemId)}
                      onAddItem={(label) => handleAddChecklistItem(activeJob.id, label)}
                      onChangeProofPhotos={(photos) => handleChangeProofPhotos(activeJob.id, photos)}
                    />

                    <ExtraItemsCard
                      job={activeJob}
                      mode={mode}
                      locale={locale}
                      onAddExtra={(lbl, qty, unit) =>
                        handleAddExtraItem(activeJob.id, lbl, qty, unit)
                      }
                      onRespondExtra={(itemId, decision) =>
                        handleRespondExtraItem(activeJob.id, itemId, decision)
                      }
                    />

                    {mode === 'provider' && activeJob.status !== 'awaiting_customer_approval' && (
                      <Button
                        size="lg"
                        className="w-full"
                        disabled={activeJob.status === 'arrived' && !activeJob.pinVerified}
                        onClick={() => handleAdvanceStatus(activeJob)}
                      >
                        {activeJob.status === 'confirmed'
                          ? t('onTheWay')
                          : activeJob.status === 'en_route'
                            ? t('arrived')
                            : activeJob.status === 'arrived'
                              ? t('startJob')
                              : t('finishJob')}
                      </Button>
                    )}

                    {mode === 'customer' && activeJob.status === 'awaiting_customer_approval' && (
                      <div className="space-y-3">
                        <SignaturePadCard
                          locale={locale}
                          defaultSignerName={authUser?.name || t('customer')}
                          signature={activeJob.customerSignature}
                          onSaveSignature={(sig) => handleSaveSignature(activeJob.id, sig)}
                        />
                        <Button
                          size="lg"
                          className="w-full"
                          onClick={() =>
                            updateJob(activeJob.id, (j) => ({
                              ...j,
                              status: 'completed',
                              completedAtIso: new Date().toISOString(),
                              warrantyDays: j.warrantyDays ?? 14,
                            }))
                          }
                        >
                          {t('confirmCompletion')}
                        </Button>
                      </div>
                    )}

                    {mode === 'provider' && activeJob.status === 'awaiting_customer_approval' && (
                      <p className="text-sm text-[var(--wn-tertiary)]">{t('waitingCustomer')}</p>
                    )}
                  </div>
                )}

                {/* Cancelled */}
                {activeJob.status === 'cancelled' && (
                  <div
                    key={`${activeJob.id}-cancelled`}
                    className="wn-stage-enter rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-error)]/30 p-6 shadow-[var(--wn-shadow-sm)] flex items-center gap-3 text-[var(--wn-error)]"
                  >
                    <XCircle className="w-6 h-6 shrink-0" />
                    <span className="font-semibold text-sm">{t('cancelled')}</span>
                  </div>
                )}

                {/* Completed -> Payment + Rate Service */}
                {activeJob.status === 'completed' && (
                  <div
                    key={`${activeJob.id}-completed`}
                    className="wn-stage-enter rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-success)]/30 p-6 shadow-[var(--wn-shadow-sm)] space-y-4"
                  >
                    <div className="flex items-center gap-2 text-[var(--wn-success)]">
                      <CheckCircle2 className="w-6 h-6" />
                      <h3 className="font-display text-[19px] font-bold">{t('completed')}</h3>
                    </div>

                    {activeJob.paymentRecorded ? (
                      <div className="rounded-[12px] bg-[var(--wn-success-container)] text-[var(--wn-on-success-container)] px-4 py-3 text-sm font-semibold flex flex-wrap items-center justify-between gap-2">
                        <span>
                          {t('paymentRecorded')} • {money(activeJob.price)}
                          {activeJob.paymentRef ? ` (${activeJob.paymentRef})` : ''}
                        </span>
                        <span className="uppercase text-xs opacity-80">{activeJob.paymentMethod}</span>
                      </div>
                    ) : activeJob.paymentMethod === 'cash' ? (
                      mode === 'customer' ? (
                        activeJob.cashReported ? (
                          <p className="text-sm text-[var(--wn-ink-variant)]">
                            {t('waitingCashConfirm')}
                          </p>
                        ) : (
                          <Button
                            size="lg"
                            className="w-full"
                            onClick={() => handleRecordPayment(activeJob)}
                          >
                            {t('reportCash')}
                          </Button>
                        )
                      ) : activeJob.cashReported ? (
                        <Button
                          size="lg"
                          className="w-full"
                          onClick={() => handleRecordPayment(activeJob)}
                        >
                          {t('confirmCash')}
                        </Button>
                      ) : (
                        <p className="text-sm text-[var(--wn-ink-variant)]">
                          {t('waitingCashConfirm')}
                        </p>
                      )
                    ) : mode === 'customer' ? (
                      <div className="grid grid-cols-2 gap-2.5">
                        <Button
                          size="lg"
                          className="w-full text-white"
                          style={{ backgroundColor: '#742384' }}
                          onClick={() => setPaymentModalJob(activeJob)}
                        >
                          {t('payWithYape')}
                        </Button>
                        <Button
                          size="lg"
                          className="w-full text-white"
                          style={{ backgroundColor: '#008C9E' }}
                          onClick={() =>
                            setPaymentModalJob({ ...activeJob, paymentMethod: 'plin' })
                          }
                        >
                          {t('payWithPlin')}
                        </Button>
                      </div>
                    ) : null}

                    <div className="flex flex-wrap gap-2.5 pt-2">
                      <Button
                        variant="secondary"
                        onClick={() => setReceiptModalJob(activeJob)}
                      >
                        <ReceiptText className="w-4 h-4 text-[var(--wn-primary)]" />
                        <span>{t('viewReceipt')}</span>
                      </Button>
                      {!activeJob.rated && (
                        <Button
                          variant="soft"
                          onClick={() => {
                            setSelectedProId(activeJob.activeProvider?.id ?? providers[0].id);
                            setPage('rate');
                          }}
                        >
                          <Star className="w-4 h-4" />
                          <span>{t('rateService')}</span>
                        </Button>
                      )}
                      <Button
                        variant="secondary"
                        onClick={() => handleBookAgain(activeJob)}
                      >
                        <RotateCcw className="w-4 h-4 text-[var(--wn-primary)]" />
                        <span>{t('bookAgain')}</span>
                      </Button>
                    </div>

                    {/* Before & After Comparison Slider */}
                    {activeJob.photos?.[0] && activeJob.completionPhotos?.[0] && (
                      <BeforeAfterSlider
                        locale={locale}
                        beforeUrl={activeJob.photos[0]}
                        afterUrl={activeJob.completionPhotos[0]}
                      />
                    )}

                    {/* Signed-off Extra Materials Summary */}
                    {activeJob.extraItems && activeJob.extraItems.length > 0 && (
                      <ExtraItemsCard
                        job={activeJob}
                        mode={mode}
                        locale={locale}
                        readOnly
                        onAddExtra={() => undefined}
                        onRespondExtra={() => undefined}
                      />
                    )}

                    {/* Signed-off Checklist & Completion Proof Photos */}
                    {(activeJob.checklist?.length || activeJob.completionPhotos?.length) ? (
                      <JobChecklistCard
                        job={activeJob}
                        mode={mode}
                        locale={locale}
                        readOnly
                        onToggleItem={() => undefined}
                        onAddItem={() => undefined}
                        onChangeProofPhotos={() => undefined}
                      />
                    ) : null}

                    {/* Saved Digital Completion Signature */}
                    {activeJob.customerSignature && (
                      <SignaturePadCard
                        locale={locale}
                        defaultSignerName={authUser?.name || t('customer')}
                        signature={activeJob.customerSignature}
                        readOnly
                      />
                    )}

                    {/* Workmanship Warranty Tracker */}
                    <WarrantyCard
                      job={activeJob}
                      locale={locale}
                      onClaimWarranty={handleClaimWarranty}
                    />
                  </div>
                )}

                {/* Chronological Job Activity Timeline */}
                <JobTimelineCard job={activeJob} locale={locale} />
              </div>
            )}
          </div>
        )}
      </div>
    );
  };

  // ==================== SETTINGS VIEW ====================
  const renderSettings = () => (
    <div className="max-w-lg mx-auto space-y-5">
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => setPage('home')}
          aria-label={t('back')}
          className="w-9 h-9 rounded-full inline-flex items-center justify-center text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
        >
          <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
        </button>
        <h1 className="font-display text-[22px] font-bold text-[var(--wn-ink)]">
          {t('settings')}
        </h1>
      </div>

      {/* Signed-in User Summary */}
      {authUser && (
        <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 flex items-center gap-3.5 shadow-[var(--wn-shadow-sm)]">
          <div className="w-12 h-12 rounded-full bg-[var(--wn-secondary-container)] text-[var(--wn-primary)] font-display font-bold flex items-center justify-center text-lg shrink-0">
            {authUser.name.slice(0, 2).toUpperCase()}
          </div>
          <div className="min-w-0">
            <div className="font-semibold text-[15px] text-[var(--wn-ink)] truncate">
              {authUser.name}
            </div>
            <div className="text-xs text-[var(--wn-ink-variant)] truncate">{authUser.email}</div>
          </div>
        </section>
      )}

      {/* PWA Install Prompt (shown on supported mobile/desktop browsers or iOS Safari) */}
      <PWAInstallButton locale={locale} variant="card" />

      {/* Account group */}
      <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 divide-y divide-[var(--wn-outline-variant)]/30 overflow-hidden shadow-[var(--wn-shadow-sm)]">
        <button
          type="button"
          onClick={() => openProvider(providers[0])}
          className="w-full flex items-center justify-between px-4 py-3.5 hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
        >
          <span className="flex items-center gap-3">
            <span className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)] inline-flex items-center justify-center">
              <User className="w-4 h-4" />
            </span>
            <span className="font-semibold text-[15px] text-[var(--wn-ink)]">{t('myProfile')}</span>
          </span>
          <ChevronRight className={`w-5 h-5 text-[var(--wn-ink-variant)] ${isRtl ? 'rotate-180' : ''}`} />
        </button>

        <button
          type="button"
          onClick={() => setPage('favorites')}
          className="w-full flex items-center justify-between px-4 py-3.5 hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
        >
          <span className="flex items-center gap-3">
            <span className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)] inline-flex items-center justify-center">
              <Heart className="w-4 h-4" />
            </span>
            <span className="font-semibold text-[15px] text-[var(--wn-ink)]">
              {t('savedFavorites')}
            </span>
          </span>
          <span className="inline-flex items-center gap-2 text-xs font-semibold text-[var(--wn-ink-variant)]">
            <span className="tabular-nums">{favorites.length}</span>
            <ChevronRight className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
          </span>
        </button>

        <button
          type="button"
          onClick={() => setPage('addresses')}
          className="w-full flex items-center justify-between px-4 py-3.5 hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
        >
          <span className="flex items-center gap-3">
            <span className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)] inline-flex items-center justify-center">
              <MapPin className="w-4 h-4" />
            </span>
            <span className="font-semibold text-[15px] text-[var(--wn-ink)]">
              {t('addressBookTitle')}
            </span>
          </span>
          <span className="inline-flex items-center gap-2 text-xs font-semibold text-[var(--wn-ink-variant)]">
            <span className="tabular-nums">{savedAddresses.length}</span>
            <ChevronRight className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
          </span>
        </button>

        <button
          type="button"
          onClick={() => setPage('providerRegister')}
          className="w-full flex items-center justify-between px-4 py-3.5 hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
        >
          <span className="flex items-center gap-3">
            <span className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)] inline-flex items-center justify-center">
              <HardHat className="w-4 h-4" />
            </span>
            <span className="font-semibold text-[15px] text-[var(--wn-ink)]">
              {t('becomeProvider')}
            </span>
          </span>
          <ChevronRight className={`w-5 h-5 text-[var(--wn-ink-variant)] ${isRtl ? 'rotate-180' : ''}`} />
        </button>

        <div className="flex items-center justify-between px-4 py-3.5">
          <span className="flex items-center gap-3">
            <span className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)] inline-flex items-center justify-center">
              <Bell className="w-4 h-4" />
            </span>
            <span className="font-semibold text-[15px] text-[var(--wn-ink)]">
              {t('notifications')}
            </span>
          </span>
          <button
            type="button"
            role="switch"
            aria-checked={notificationsOn}
            onClick={() => setNotificationsOn((v) => !v)}
            className={`w-12 h-7 rounded-full p-1 transition flex cursor-pointer ${
              notificationsOn
                ? 'bg-[var(--wn-primary)] justify-end'
                : 'bg-[var(--wn-outline-variant)] justify-start'
            }`}
          >
            <span className="w-5 h-5 rounded-full bg-[var(--wn-on-primary)] shadow-sm" />
          </button>
        </div>

        <div className="flex items-center justify-between px-4 py-3.5">
          <span className="flex items-center gap-3">
            <span className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)]/60 text-[#F59E0B] inline-flex items-center justify-center">
              <Moon className="w-4 h-4 fill-current" />
            </span>
            <span className="font-semibold text-[15px] text-[var(--wn-ink)]">{t('darkTheme')}</span>
          </span>
          <button
            type="button"
            role="switch"
            aria-checked={darkMode}
            onClick={() => setDarkMode((v) => !v)}
            className={`w-12 h-7 rounded-full p-1 transition flex cursor-pointer ${
              darkMode
                ? 'bg-[var(--wn-primary)] justify-end'
                : 'bg-[var(--wn-outline-variant)] justify-start'
            }`}
          >
            <span className="w-5 h-5 rounded-full bg-[var(--wn-on-primary)] shadow-sm" />
          </button>
        </div>
      </section>

      {/* Role Mode Switcher */}
      <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 space-y-3 shadow-[var(--wn-shadow-sm)]">
        <div className="font-semibold text-[15px] text-[var(--wn-ink)]">{t('roleMode')}</div>
        <div className="grid grid-cols-3 gap-2">
          {(['customer', 'provider', 'admin'] as Mode[]).map((r) => (
            <button
              key={r}
              type="button"
              onClick={() => switchRole(r)}
              className={`py-2.5 rounded-[12px] text-xs font-semibold transition cursor-pointer ${
                mode === r
                  ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                  : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink)] hover:bg-[var(--wn-surface-mid)]'
              }`}
            >
              {r === 'admin' ? t('adminMode') : t(r)}
            </button>
          ))}
        </div>
      </section>

      {/* Language Selector */}
      <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 space-y-3 shadow-[var(--wn-shadow-sm)]">
        <div className="flex items-center gap-3">
          <span className="w-9 h-9 rounded-full bg-[var(--wn-secondary-container)]/60 text-[var(--wn-primary)] inline-flex items-center justify-center">
            <Globe className="w-4 h-4" />
          </span>
          <div>
            <h2 className="font-semibold text-[15px] text-[var(--wn-ink)]">{t('appLanguage')}</h2>
            <p className="text-xs text-[var(--wn-ink-variant)]">{t('langSub')}</p>
          </div>
        </div>
        <div className="grid grid-cols-3 gap-2">
          {(
            [
              ['es', 'Español'],
              ['en', 'English'],
              ['he', 'עברית (RTL)'],
            ] as Array<[Locale, string]>
          ).map(([code, label]) => (
            <button
              key={code}
              type="button"
              onClick={() => setLocale(code)}
              className={`py-2.5 px-2 rounded-[12px] text-xs font-semibold transition cursor-pointer ${
                locale === code
                  ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                  : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink)] hover:bg-[var(--wn-surface-mid)]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </section>

      {/* Support Group */}
      <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 divide-y divide-[var(--wn-outline-variant)]/30 overflow-hidden shadow-[var(--wn-shadow-sm)]">
        <button
          type="button"
          onClick={() => setPage('help')}
          className="w-full flex items-center justify-between px-4 py-3.5 hover:bg-[var(--wn-surface-low)] cursor-pointer"
        >
          <span className="flex items-center gap-3">
            <span className="w-9 h-9 rounded-full bg-[var(--wn-surface-low)] text-[var(--wn-primary)] inline-flex items-center justify-center">
              <HelpCircle className="w-4 h-4" />
            </span>
            <span className="font-semibold text-[15px] text-[var(--wn-ink)]">
              {t('helpSupport')}
            </span>
          </span>
          <ChevronRight className={`w-5 h-5 text-[var(--wn-ink-variant)] ${isRtl ? 'rotate-180' : ''}`} />
        </button>

        <button
          type="button"
          onClick={() => setToast('WORKNOW Perú v0.9.0')}
          className="w-full flex items-center justify-between px-4 py-3.5 hover:bg-[var(--wn-surface-low)] cursor-pointer"
        >
          <span className="flex items-center gap-3">
            <span className="w-9 h-9 rounded-full bg-[var(--wn-surface-low)] text-[var(--wn-primary)] inline-flex items-center justify-center">
              <Info className="w-4 h-4" />
            </span>
            <span className="font-semibold text-[15px] text-[var(--wn-ink)]">
              {t('aboutWorknow')}
            </span>
          </span>
          <ChevronRight className={`w-5 h-5 text-[var(--wn-ink-variant)] ${isRtl ? 'rotate-180' : ''}`} />
        </button>
      </section>

      {/* Local Data Backup, Restore & Reset */}
      <section className="rounded-[16px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-3">
        <div className="space-y-0.5">
          <h3 className="font-semibold text-[15px] text-[var(--wn-ink)]">
            {t('dataToolsTitle')}
          </h3>
          <p className="text-xs text-[var(--wn-ink-variant)]">{t('dataToolsSub')}</p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button size="sm" variant="soft" onClick={handleExportJsonBackup}>
            <Download className="w-3.5 h-3.5" />
            {t('exportJsonBtn')}
          </Button>
          <input
            ref={importBackupRef}
            type="file"
            accept="application/json,.json"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) handleImportJsonBackup(file);
              e.target.value = '';
            }}
          />
          <Button
            size="sm"
            variant="soft"
            loading={isRestoringBackup}
            onClick={() => importBackupRef.current?.click()}
          >
            {!isRestoringBackup && <Upload className="w-3.5 h-3.5" />}
            {t('importJsonBtn')}
          </Button>
          {!resetConfirming ? (
            <Button size="sm" variant="secondary" onClick={() => setResetConfirming(true)}>
              <RotateCcw className="w-3.5 h-3.5" />
              {t('resetDataBtn')}
            </Button>
          ) : (
            <div className="flex items-center gap-2">
              <Button size="sm" variant="danger" onClick={handleResetLocalData}>
                {t('resetConfirmText')}
              </Button>
              <Button size="sm" variant="ghost" onClick={() => setResetConfirming(false)}>
                {t('cancel')}
              </Button>
            </div>
          )}
        </div>
      </section>

      <Button
        variant="danger"
        size="lg"
        className="w-full"
        onClick={() => {
          setAuthUser(null);
          setMode('customer');
          setPage('home');
          setAuthStage('auth');
        }}
      >
        {t('signOut')}
      </Button>
    </div>
  );

  return (
    <div dir={isRtl ? 'rtl' : 'ltr'} className="min-h-screen bg-[var(--wn-bg)] flex">
      {/* Desktop Persistent Sidebar */}
      <aside className="hidden lg:flex lg:w-[252px] lg:flex-col lg:shrink-0 border-e border-[var(--wn-outline-variant)]/40 bg-[var(--wn-surface)] sticky top-0 h-screen p-4 justify-between">
        <div className="space-y-6">
          <button
            type="button"
            onClick={() => setPage('home')}
            className="px-2 pt-1 text-start cursor-pointer"
          >
            <WorknowLogo />
          </button>

          <div className="grid grid-cols-3 gap-1 rounded-full bg-[var(--wn-surface-low)] p-1">
            {(['customer', 'provider', 'admin'] as Mode[]).map((r) => (
              <button
                key={r}
                type="button"
                onClick={() => switchRole(r)}
                className={`py-1.5 rounded-full text-[11px] font-semibold transition cursor-pointer ${
                  mode === r
                    ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                    : 'text-[var(--wn-ink-variant)] hover:text-[var(--wn-ink)]'
                }`}
              >
                {r === 'admin' ? t('adminMode') : r === 'provider' ? 'Pro' : t('customer')}
              </button>
            ))}
          </div>

          <nav className="space-y-1">
            {[
              { key: 'home' as Page, label: t('home'), icon: Home },
              { key: 'search' as Page, label: t('searchPros'), icon: Search },
              { key: 'categories' as Page, label: t('categories'), icon: Grid },
              { key: 'favorites' as Page, label: t('favorites'), icon: Heart },
              { key: 'create' as Page, label: t('publishJob'), icon: Briefcase },
              { key: 'job' as Page, label: t('myJobs'), icon: ClipboardList },
              { key: 'chat' as Page, label: t('chat'), icon: MessageSquare },
              { key: 'providerRegister' as Page, label: t('proOnboardingTitle'), icon: HardHat },
              { key: 'settings' as Page, label: t('settings'), icon: User },
            ].map((item) => {
              const IconComp = item.icon;
              const active = page === item.key;
              return (
                <button
                  key={item.key}
                  type="button"
                  onClick={() => {
                    if (item.key === 'create') setPublishConfirmed(false);
                    setPage(item.key);
                  }}
                  className={`w-full min-h-[40px] rounded-[12px] px-3 flex items-center gap-3 text-sm font-semibold transition cursor-pointer ${
                    active
                      ? 'bg-[var(--wn-secondary-container)]/70 text-[var(--wn-primary)]'
                      : 'text-[var(--wn-ink-variant)] hover:bg-[var(--wn-surface-low)]'
                  }`}
                >
                  <IconComp className="w-4 h-4 shrink-0" />
                  <span className="truncate">{item.label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        <div className="pt-4 border-t border-[var(--wn-outline-variant)]/40 space-y-2.5">
          <button
            type="button"
            onClick={() => setGlobalSearchOpen(true)}
            className="w-full py-2 px-3 rounded-full bg-[var(--wn-surface-low)] text-xs font-semibold text-[var(--wn-ink)] inline-flex items-center justify-between cursor-pointer hover:bg-[var(--wn-surface-mid)]"
          >
            <span className="inline-flex items-center gap-2">
              <Search className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
              <span>{t('searchNav')}</span>
            </span>
            <span className="font-mono-num text-[10px] px-1.5 py-0.5 rounded bg-[var(--wn-surface)] text-[var(--wn-ink-variant)]">
              {t('globalSearchShortcut')}
            </span>
          </button>
          <PWAInstallButton locale={locale} variant="sidebar" />
          <button
            type="button"
            onClick={() => setNotifOpen(true)}
            className="w-full py-2 px-3 rounded-full bg-[var(--wn-surface-low)] text-xs font-semibold text-[var(--wn-ink)] inline-flex items-center justify-between cursor-pointer hover:bg-[var(--wn-surface-mid)]"
          >
            <span className="inline-flex items-center gap-2">
              <Bell className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
              <span>{t('notifications')}</span>
            </span>
            {unreadNotifCount > 0 && (
              <span className="min-w-[18px] h-[18px] px-1 rounded-full bg-[var(--wn-primary)] text-[var(--wn-on-primary)] text-[10px] font-bold flex items-center justify-center tabular-nums">
                {unreadNotifCount}
              </span>
            )}
          </button>
          <div className="flex items-center justify-between gap-2 px-1">
            <button
              type="button"
              onClick={() => setDarkMode((v) => !v)}
              className="flex-1 py-2 rounded-full bg-[var(--wn-surface-low)] text-xs font-semibold text-[var(--wn-ink)] inline-flex items-center justify-center gap-1.5 cursor-pointer"
            >
              <Moon className="w-3.5 h-3.5 text-[#F59E0B]" />
              <span>{darkMode ? 'Dark' : 'Light'}</span>
            </button>
            <button
              type="button"
              onClick={() =>
                setLocale((prev) => (prev === 'es' ? 'en' : prev === 'en' ? 'he' : 'es'))
              }
              className="px-3.5 py-2 rounded-full bg-[var(--wn-surface-low)] text-xs font-bold uppercase text-[var(--wn-primary)] cursor-pointer"
            >
              {locale}
            </button>
          </div>
        </div>
      </aside>

      {/* Main Content */}
      <div className="flex-1 min-w-0 flex flex-col">
        <main className="flex-1 w-full max-w-5xl mx-auto px-4 sm:px-6 py-4 sm:py-6 pb-24 lg:pb-10">
          {announcement.enabled && announcement.message && !bannerDismissed && mode !== 'admin' && (
            <div className="mb-4 rounded-[14px] bg-[var(--wn-primary)] text-[var(--wn-on-primary)] px-4 py-2.5 flex items-center justify-between gap-3 text-xs font-semibold shadow-[var(--wn-shadow-sm)] wn-no-print">
              <div className="flex items-center gap-2 min-w-0">
                <Megaphone className="w-4 h-4 shrink-0" />
                <span className="truncate">{announcement.message}</span>
              </div>
              <button
                type="button"
                onClick={() => setBannerDismissed(true)}
                aria-label={t('close')}
                className="w-6 h-6 rounded-full hover:bg-white/20 inline-flex items-center justify-center shrink-0 cursor-pointer"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          )}
          {page === 'home' && renderHome()}
          {page === 'search' && (
            <SearchProsView
              locale={locale}
              providers={providers}
              city={selectedCity}
              cityCenter={cityObj.center}
              onBack={() => setPage('home')}
              onSelectProvider={openProvider}
              onCityChange={setSelectedCity}
              compareIds={compareIds}
              onToggleCompare={handleToggleCompare}
            />
          )}
          {page === 'categories' && (
            <CategoriesView
              locale={locale}
              providers={providers}
              onBack={() => setPage('home')}
              onSelectProvider={openProvider}
              onPostInCategory={(cat) => {
                setCategoryKey(cat);
                setPublishConfirmed(false);
                setPage('create');
              }}
            />
          )}
          {page === 'favorites' && (
            <FavoritesView
              locale={locale}
              providers={providers}
              favoriteIds={favorites}
              compareIds={compareIds}
              onToggleCompare={handleToggleCompare}
              onBack={() => setPage('home')}
              onBrowse={() => setPage('search')}
              onToggleFavorite={toggleFavorite}
              onSelectProvider={openProvider}
            />
          )}
          {page === 'providerRegister' && (
            <ProviderRegisterWizard
              locale={locale}
              city={selectedCity}
              onBack={() => setPage('home')}
              onSubmitted={handleProviderApplicationSubmitted}
              onGoToAdmin={() => {
                setMode('admin');
                setPage('home');
              }}
            />
          )}
          {page === 'create' && renderCreate()}
          {page === 'job' && renderJob()}
          {page === 'providerProfile' && (
            <ProviderProfileView
              locale={locale}
              provider={selectedPro}
              onBack={() => setPage('home')}
              onRequestService={(pro) => {
                setCategoryKey(pro.categoryKey);
                setPreferredProviderId(pro.id);
                setFallbackToQueue(true);
                setPublishConfirmed(false);
                setPage('create');
              }}
            />
          )}
          {page === 'rate' && (
            <RateServiceView
              locale={locale}
              job={activeJob}
              provider={selectedPro}
              onBack={() => setPage('home')}
              onSubmitReview={handleSubmitReview}
            />
          )}
          {page === 'chat' && (
            <BookingChat
              jobs={jobs}
              activeJob={activeJob}
              messages={messages}
              mode={mode}
              locale={locale}
              onSelectJob={setSelectedJobId}
              onSend={handleSendMessage}
              onRespondOffer={handleRespondOffer}
            />
          )}
          {page === 'disputes' && (
            <BookingDisputes
              jobs={jobs}
              disputes={disputes}
              locale={locale}
              onSubmit={handleSubmitDispute}
            />
          )}
          {page === 'addresses' && (
            <AddressBookView
              locale={locale}
              addresses={savedAddresses}
              onBack={() => setPage('settings')}
              onAdd={handleAddAddress}
              onDelete={handleDeleteAddress}
            />
          )}
          {page === 'help' && (
            <HelpCenterView
              locale={locale}
              onBack={() => setPage('settings')}
              onOpenSupport={() => setPage('disputes')}
            />
          )}
          {page === 'settings' && renderSettings()}
        </main>
      </div>

      {/* Mobile 4-tab Bottom Navigation */}
      <nav
        aria-label="Navegación principal"
        className="lg:hidden fixed bottom-0 inset-x-0 z-30 bg-[var(--wn-surface)] border-t border-[var(--wn-outline-variant)]/40 px-3 py-2 grid grid-cols-4 shadow-[var(--wn-shadow-sm)]"
      >
        {bottomNav.map((item) => {
          const IconComp = item.icon;
          const active =
            page === item.key ||
            (item.key === 'home' &&
              (page === 'providerProfile' || page === 'categories' || page === 'favorites')) ||
            (item.key === 'job' && (page === 'create' || page === 'rate' || page === 'chat'));
          return (
            <button
              key={item.key}
              type="button"
              onClick={() => setPage(item.key)}
              className={`flex flex-col items-center justify-center gap-0.5 py-1 text-[11px] font-semibold transition cursor-pointer ${
                active ? 'text-[var(--wn-primary)]' : 'text-[var(--wn-ink-variant)]'
              }`}
            >
              <IconComp className="w-5 h-5" strokeWidth={active ? 2.2 : 1.8} />
              <span>{item.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Interactive Notification Center */}
      <NotificationCenter
        locale={locale}
        notifications={appNotifications}
        open={notifOpen}
        onClose={() => setNotifOpen(false)}
        onMarkAllRead={() =>
          setAppNotifications((prev) => prev.map((n) => ({ ...n, read: true })))
        }
        onSelect={(n) => {
          setAppNotifications((prev) =>
            prev.map((x) => (x.id === n.id ? { ...x, read: true } : x)),
          );
          if (n.jobId) setSelectedJobId(n.jobId);
          if (n.targetPage) setPage(n.targetPage);
          setNotifOpen(false);
        }}
      />

      {/* Yape / Plin QR Payment Modal */}
      {paymentModalJob && (
        <PaymentModal
          locale={locale}
          job={paymentModalJob}
          initialMethod={paymentModalJob.paymentMethod === 'plin' ? 'plin' : 'yape'}
          onClose={() => setPaymentModalJob(null)}
          onConfirm={(method, refCode) => handleConfirmQrPayment(paymentModalJob, method, refCode)}
        />
      )}

      {/* Shareable / Printable Job Receipt Modal */}
      {receiptModalJob && (
        <JobReceiptModal
          locale={locale}
          job={receiptModalJob}
          customerName={authUser?.name || t('customer')}
          onClose={() => setReceiptModalJob(null)}
          onBookAgain={handleBookAgain}
        />
      )}

      {/* Toast */}
      {toast && (
        <div
          role="status"
          className="fixed bottom-20 lg:bottom-6 left-1/2 -translate-x-1/2 z-50 rounded-full bg-[var(--wn-inverse-surface)] text-[var(--wn-inverse-on-surface)] px-5 py-2.5 text-sm font-medium shadow-[var(--wn-shadow-lg)] whitespace-nowrap wn-no-print"
        >
          {toast}
        </div>
      )}
      {/* Floating Compare Bar */}
      {compareIds.length > 0 && (page === 'search' || page === 'favorites') && (
        <div className="fixed bottom-20 lg:bottom-6 inset-x-0 z-40 flex justify-center px-4 pointer-events-none wn-no-print">
          <div className="pointer-events-auto rounded-full bg-[var(--wn-inverse-surface)] text-[var(--wn-inverse-on-surface)] px-4 py-2 shadow-[var(--wn-shadow-lg)] flex items-center gap-3">
            <Scale className="w-4 h-4 text-[#FDBA74] shrink-0" />
            <span className="text-xs font-semibold whitespace-nowrap">
              {compareIds.length}/3
            </span>
            <button
              type="button"
              onClick={() => setCompareIds([])}
              className="text-xs font-semibold opacity-80 hover:opacity-100 cursor-pointer"
            >
              {t('compareClear')}
            </button>
            <Button size="sm" onClick={() => setCompareModalOpen(true)}>
              {t('compareSelected')}
            </Button>
          </div>
        </div>
      )}

      {/* Side-by-Side Provider Comparison Modal */}
      {compareModalOpen && compareIds.length > 0 && (
        <CompareProsModal
          locale={locale}
          providers={providers.filter((p) => compareIds.includes(p.id))}
          onClose={() => setCompareModalOpen(false)}
          onRemove={(id) =>
            setCompareIds((prev) => {
              const next = prev.filter((x) => x !== id);
              if (next.length === 0) setCompareModalOpen(false);
              return next;
            })
          }
          onRequestService={(pro) => {
            setCategoryKey(pro.categoryKey);
            setPreferredProviderId(pro.id);
            setFallbackToQueue(true);
            setPublishConfirmed(false);
            setPage('create');
          }}
        />
      )}

      {/* Global Search Command Palette */}
      <GlobalSearchModal
        open={globalSearchOpen}
        locale={locale}
        city={selectedCity}
        providers={providers}
        jobs={jobs}
        onClose={() => setGlobalSearchOpen(false)}
        onSelectProvider={openProvider}
        onSelectJob={(jobId) => {
          setSelectedJobId(jobId);
          setPage('job');
        }}
        onSelectBundle={handleSelectBundle}
        onOpenHelp={() => setPage('help')}
      />

      {/* Offline Indicator */}
      <OfflineIndicator locale={locale} />
    </div>
  );
}
