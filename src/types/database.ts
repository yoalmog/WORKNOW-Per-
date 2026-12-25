export type AppRole = 'customer' | 'provider' | 'admin' | 'support';
export type Mode = 'customer' | 'provider' | 'admin';
export type Locale = 'es' | 'en' | 'he';
export type ThemeMode = 'system' | 'light' | 'dark';
export type Page =
  | 'home'
  | 'search'
  | 'categories'
  | 'favorites'
  | 'create'
  | 'job'
  | 'providerProfile'
  | 'providerRegister'
  | 'rate'
  | 'chat'
  | 'disputes'
  | 'addresses'
  | 'help'
  | 'settings';

export type AuthStage = 'onboarding' | 'auth' | 'ready';

export type JobStatus =
  | 'published'
  | 'searching'
  | 'candidate_pending'
  | 'confirmed'
  | 'en_route'
  | 'arrived'
  | 'in_progress'
  | 'awaiting_customer_approval'
  | 'completed'
  | 'cancelled'
  | 'disputed'
  | 'expired';

export type PaymentMethod = 'cash' | 'yape' | 'plin' | 'digital';
export type PaymentStatus =
  | 'created'
  | 'pending'
  | 'approved'
  | 'rejected'
  | 'refunded'
  | 'cash_reported'
  | 'cash_confirmed'
  | 'charged_back';

export type CategoryKey =
  | 'electricity'
  | 'plumbing'
  | 'repairs'
  | 'painting'
  | 'cleaning'
  | 'gardening';

export type GeoPoint = {
  latitude: number;
  longitude: number;
};

export type PortfolioItem = {
  id: string;
  title: string;
  district: string;
  imageUrl: string;
};

export type ReviewItem = {
  id: string;
  author: string;
  dateLabel: string;
  rating: number;
  comment: string;
  photoUrls?: string[];
};

export type Provider = {
  id: string;
  name: string;
  trade: string;
  rating: number;
  reviewCount: number;
  jobs: number;
  satisfaction: number;
  experienceYears: number;
  distance: string;
  distanceKm: number;
  eta: string;
  verified: boolean;
  initials: string;
  tint: string;
  avatarUrl?: string;
  city: string;
  district: string;
  limaDistrict?: string;
  bio: string;
  categories: string[];
  categoryKey: CategoryKey;
  coordinates: GeoPoint;
  limaCoordinates: GeoPoint;
  acceptingJobs: boolean;
  approvalState: 'verified' | 'pending' | 'suspended' | 'rejected';
  dniMasked?: string;
  backgroundChecked?: boolean;
  verifiedDate?: string;
  portfolio: PortfolioItem[];
  reviews: ReviewItem[];
};

export type RecurrenceType = 'once' | 'weekly' | 'biweekly' | 'monthly';

export type JobChecklistItem = {
  id: string;
  label: string;
  done: boolean;
};

export type Job = {
  id: string;
  title: string;
  description: string;
  category: string;
  categoryKey: CategoryKey;
  price: number;
  city: string;
  district: string;
  addressLine: string;
  location?: GeoPoint;
  photos?: string[];
  paymentMethod: PaymentMethod;
  isUrgent: boolean;
  status: JobStatus;
  activeProvider: Provider | null;
  createdAt: string;
  cashReported?: boolean;
  paymentRecorded?: boolean;
  paymentRef?: string;
  rated?: boolean;
  isDirectHire?: boolean;
  fallbackToQueue?: boolean;
  scheduledDate?: string;
  scheduledSlot?: string;
  safetyPin?: string;
  pinVerified?: boolean;
  recurrence?: RecurrenceType;
  checklist?: JobChecklistItem[];
  completionPhotos?: string[];
  completedAtIso?: string;
  warrantyDays?: number;
  extraItems?: ExtraCostItem[];
  activityLog?: JobActivityEvent[];
  quotes?: JobQuote[];
  customerSignature?: JobSignature;
};

export type JobQuote = {
  id: string;
  providerId: string;
  providerName: string;
  trade: string;
  rating: number;
  reviewCount: number;
  verified: boolean;
  price: number;
  eta: string;
  note: string;
  createdAt: string;
  status: 'pending' | 'accepted' | 'declined';
};

export type JobSignature = {
  signerName: string;
  dataUrl: string;
  signedAt: string;
};

export type JobActivityEvent = {
  id: string;
  label: string;
  timestamp: string;
  kind: 'status' | 'pin' | 'payment' | 'extra' | 'rating' | 'created' | 'quote' | 'signature';
};

export type ExtraCostItem = {
  id: string;
  label: string;
  qty: number;
  unitPrice: number;
  status: 'pending' | 'approved' | 'rejected';
  createdAt: string;
};

export type SavedAddress = {
  id: string;
  label: string;
  city: string;
  district: string;
  street: string;
  accessNote?: string;
};

export type PlatformAnnouncement = {
  enabled: boolean;
  message: string;
  updatedAt: string;
};

export type ChatMessage = {
  id: string;
  jobId: string;
  senderRole: 'customer' | 'provider';
  senderName: string;
  body: string;
  createdAt: string;
  imageUrl?: string;
  offerAmount?: number;
  offerStatus?: 'pending' | 'accepted' | 'rejected';
};

export type DisputeReason = 'quality' | 'payment' | 'conduct' | 'no_show';
export type DisputeStatus = 'open' | 'investigating' | 'resolved' | 'rejected';

export type DisputeRecord = {
  id: string;
  bookingId: string;
  jobTitle: string;
  partyLabel: string;
  categoryLabel: string;
  reason: DisputeReason;
  description: string;
  status: DisputeStatus;
  openedByRole: 'customer' | 'provider';
  resolution?: string;
  createdAt: string;
};

export type ProviderApplication = {
  id: string;
  providerId: string;
  fullName: string;
  specialty: string;
  bio: string;
  categories: string[];
  categoryKey: CategoryKey;
  zone: string;
  city: string;
  experienceYears: number;
  avatarUrl?: string;
  documentsStatus: 'verified' | 'pending';
  documentsLabel: string;
  status: 'pending' | 'approved' | 'rejected';
  createdAt: string;
};

export type PaymentRecord = {
  id: string;
  jobId: string;
  jobTitle: string;
  method: PaymentMethod;
  status: PaymentStatus;
  grossAmount: number;
  platformFee: number;
  referenceCode?: string;
  createdAt: string;
};

export type NotificationKind = 'job' | 'payment' | 'message';

export type AppNotification = {
  id: string;
  kind: NotificationKind;
  title: string;
  body: string;
  createdAt: string;
  read: boolean;
  targetPage?: Page;
  jobId?: string;
};

export type AuthUser = {
  name: string;
  email: string;
  provider: 'email' | 'google' | 'guest';
};
