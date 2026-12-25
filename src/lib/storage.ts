export function loadStored<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

export function saveStored<T>(key: string, value: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors gracefully
  }
}

export function readFilesAsDataUrls(files: FileList | null, maxCount = 4): Promise<string[]> {
  if (!files || files.length === 0) return Promise.resolve([]);
  const list = Array.from(files).slice(0, maxCount);
  return Promise.all(
    list.map(
      (file) =>
        new Promise<string>((resolve, reject) => {
          const reader = new FileReader();
          reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '');
          reader.onerror = () => reject(reader.error);
          reader.readAsDataURL(file);
        }),
    ),
  ).then((urls) => urls.filter(Boolean));
}

export const STORAGE_KEYS = {
  authUser: 'worknow-auth-user',
  onboardingDone: 'worknow-onboarding-done',
  darkMode: 'worknow-dark-mode',
  notifications: 'worknow-notifications',
  locale: 'worknow-locale',
  city: 'worknow-city',
  mode: 'worknow-mode',
  providers: 'worknow-providers-v2',
  applications: 'worknow-applications-v2',
  disputes: 'worknow-disputes-v2',
  payments: 'worknow-payments-v2',
  favorites: 'worknow-favorites-v2',
  jobs: 'worknow-jobs-v2',
  selectedJobId: 'worknow-selected-job-id',
  messages: 'worknow-messages-v2',
  appNotifications: 'worknow-notifications-v2',
  providerBlockedSlots: 'worknow-blocked-slots-v2',
  savedAddresses: 'worknow-addresses-v2',
  announcement: 'worknow-announcement-v2',
} as const;
