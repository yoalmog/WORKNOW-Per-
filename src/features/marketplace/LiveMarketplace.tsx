import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Linking,
  Pressable,
  SafeAreaView,
  ScrollView,
  StatusBar,
  StyleSheet,
  Switch,
  Text,
  TextInput,
  View,
} from 'react-native';
import type { Session } from '@supabase/supabase-js';
import { Icon } from '../../components/Icon';
import { AdminDashboard } from './AdminDashboard';
import { BookingChat } from './BookingChat';
import { BookingDisputes } from '../disputes/BookingDisputes';
import { LocationPicker, type Coordinates } from '../location/LocationPicker';
import { registerPushDevice } from '../../lib/services/notifications';
import { createMercadoPagoCheckout, startMercadoPagoConnection } from '../../lib/payments/mercadoPago';
import { tokens } from '../../theme/tokens';
import { getActivePalette, getActiveTheme } from '../../theme/theme';
import { withFonts } from '../../theme/fonts';
import type { AppRole, JobStatus, PaymentMethod } from '../../types/database';
import type { ThemeMode } from '../../theme/theme';
import { requireSupabase } from '../../lib/supabase';
import { signOut } from '../../lib/services/auth';
import {
  advanceJobStatus,
  approveJobCandidate,
  cancelJob,
  claimJobPriority,
  confirmCashPayment,
  confirmJobCompletion,
  createJob,
  rejectJobCandidate,
  reportCashPayment,
  withdrawJobPriority,
} from '../../lib/services/marketplace';

type Locale = 'es' | 'en' | 'he';
type Category = { id: string; slug: string; name_es: string; name_en: string; name_he: string; icon: string; requires_license: boolean };
type JobRow = {
  id: string; title: string; description: string; category_id: string; offered_price: number; currency: 'PEN';
  city: string; region: string; status: JobStatus; payment_method: PaymentMethod; created_at: string;
  active_candidate_id: string | null; approval_deadline: string | null; assigned_provider_id: string | null;
};
type ProviderCard = {
  user_id: string; display_name: string; headline: string | null; rating: number; review_count: number; completed_jobs: number;
};
type CandidateRow = { id: string; job_id: string; provider_id: string; queue_position: number; expires_at: string | null; status: string };
type BookingRow = { id: string; job_id: string; customer_id: string; provider_id: string; agreed_price: number; status: string };
type PaymentRow = { id: string; booking_id: string; method: PaymentMethod; status: string; platform_fee: number; gross_amount: number };

type Copy = Record<string, string>;
const COPY: Record<Locale, Copy> = {
  es: {
    brandSub: 'Servicios locales · Perú', customer: 'Cliente', provider: 'Profesional', home: 'Mis solicitudes', newJob: 'Publicar trabajo', account: 'Cuenta', signOut: 'Cerrar sesión',
    hello: 'Hola', intro: 'Encuentra ayuda de confianza y define cuánto quieres pagar.',
    createTitle: 'Publica un trabajo', title: '¿Qué necesitas resolver?', description: 'Describe el trabajo', category: 'Categoría', city: 'Ciudad', address: 'Dirección exacta', district: 'Distrito (opcional)', price: 'Tu oferta (S/)', payment: 'Forma de pago', cash: 'Efectivo', digital: 'Digital', publish: 'Publicar solicitud',
    yourJobs: 'Tus solicitudes', emptyJobs: 'Todavía no publicaste solicitudes.', searching: 'Buscando profesionales', pending: 'Esperando tu aprobación', confirmed: 'Profesional confirmado', en_route: 'En camino', arrived: 'Ha llegado', in_progress: 'Trabajo en curso', awaiting_customer_approval: 'Pendiente de tu confirmación', completed: 'Completado', cancelled: 'Cancelado', disputed: 'En disputa', expired: 'Caducado', published: 'Publicado',
    priorityTitle: 'Un profesional aceptó tu precio', priorityText: 'Revisa su perfil. Solo se confirma la reserva cuando tú lo apruebas.', approve: 'Confirmar profesional', reject: 'Rechazar y ver siguiente', timeLeft: 'Tiempo restante',
    providerTitle: 'Trabajos cerca de ti', providerIntro: 'Acepta solo solicitudes que coincidan con tu experiencia y tu zona.', online: 'Disponible para solicitudes', offline: 'No disponible', noJobs: 'No hay solicitudes compatibles en este momento.', takePriority: 'Aceptar precio y pedir prioridad', queued: 'Estás en la cola. Espera tu turno.', priority: 'Tienes prioridad; espera la respuesta del cliente.', withdraw: 'Retirar mi solicitud', startRoute: 'Marcar en camino', markArrived: 'Confirmar llegada', startWork: 'Iniciar trabajo', finishWork: 'Terminar trabajo',
    application: 'Ofrecer mis servicios', applyTitle: 'Solicitar perfil profesional', applyText: 'El equipo revisará tu información antes de habilitar la recepción de trabajos.', headline: 'Tu especialidad', bio: 'Experiencia y descripción', sendApplication: 'Enviar solicitud', applicationPending: 'Tu solicitud está pendiente de revisión.', verified: 'Profesional verificado', pendingVerify: 'Perfil en revisión',
    exactLocationNote: 'La dirección exacta solo se comparte con el profesional después de confirmar la reserva.', digitalNotice: 'El pago digital está preparado, pero solo se activará después de aprobar y configurar Mercado Pago Marketplace. No se realizará ningún cobro hasta entonces.', cashReport: 'Confirmar efectivo recibido', cashConfirm: 'Confirmar pago en efectivo', cashWaiting: 'El profesional indicó que recibió el efectivo.', paymentPending: 'El pago se habilita cuando el trabajo esté completado.', completion: 'Confirmar trabajo terminado', cancel: 'Cancelar solicitud',
    loading: 'Cargando tus datos…', saving: 'Guardando…', retry: 'Reintentar', refresh: 'Actualizar', profile: 'Perfil', language: 'Idioma', welcomeAccount: 'Sesión iniciada como', noAddress: 'Introduce la dirección exacta.', error: 'No se pudo completar la operación.', jobCreated: 'Solicitud publicada. Los profesionales compatibles ya pueden verla.',
  },
  en: {
    brandSub: 'Local services · Peru', customer: 'Customer', provider: 'Professional', home: 'My requests', newJob: 'Post a job', account: 'Account', signOut: 'Sign out',
    hello: 'Hello', intro: 'Find trusted help and decide what you are willing to pay.',
    createTitle: 'Post a job', title: 'What needs fixing?', description: 'Describe the work', category: 'Category', city: 'City', address: 'Exact address', district: 'District (optional)', price: 'Your offer (S/)', payment: 'Payment method', cash: 'Cash', digital: 'Digital', publish: 'Publish request',
    yourJobs: 'Your requests', emptyJobs: 'You have not posted any requests yet.', searching: 'Finding professionals', pending: 'Waiting for your approval', confirmed: 'Professional confirmed', en_route: 'On the way', arrived: 'Arrived', in_progress: 'Work in progress', awaiting_customer_approval: 'Awaiting your confirmation', completed: 'Completed', cancelled: 'Cancelled', disputed: 'Disputed', expired: 'Expired', published: 'Published',
    priorityTitle: 'A professional accepted your price', priorityText: 'Review their profile. The booking is created only after you approve.', approve: 'Confirm professional', reject: 'Reject and see next', timeLeft: 'Time left',
    providerTitle: 'Jobs near you', providerIntro: 'Accept requests that match your skills and service area.', online: 'Available for requests', offline: 'Unavailable', noJobs: 'No matching requests right now.', takePriority: 'Accept price and request priority', queued: 'You are in the queue. Wait for your turn.', priority: 'You have priority; wait for the customer response.', withdraw: 'Withdraw my request', startRoute: 'Mark as on the way', markArrived: 'Confirm arrival', startWork: 'Start work', finishWork: 'Finish work',
    application: 'Offer my services', applyTitle: 'Apply as a professional', applyText: 'Our team reviews your details before enabling job access.', headline: 'Your specialty', bio: 'Experience and description', sendApplication: 'Send application', applicationPending: 'Your application is pending review.', verified: 'Verified professional', pendingVerify: 'Profile under review',
    exactLocationNote: 'The exact address is shared only after the booking is confirmed.', digitalNotice: 'Digital checkout is prepared but will activate only after Mercado Pago Marketplace approval and configuration. No charge will be made before that.', cashReport: 'Confirm cash received', cashConfirm: 'Confirm cash payment', cashWaiting: 'The professional reported receiving the cash.', paymentPending: 'Payment becomes available after the job is completed.', completion: 'Confirm work completed', cancel: 'Cancel request',
    loading: 'Loading your data…', saving: 'Saving…', retry: 'Retry', refresh: 'Refresh', profile: 'Profile', language: 'Language', welcomeAccount: 'Signed in as', noAddress: 'Enter the exact address.', error: 'The operation could not be completed.', jobCreated: 'Request published. Matching professionals can now see it.',
  },
  he: {
    brandSub: 'שירותים מקומיים · פרו', customer: 'לקוח', provider: 'בעל מקצוע', home: 'העבודות שלי', newJob: 'פרסום עבודה', account: 'חשבון', signOut: 'התנתקות',
    hello: 'שלום', intro: 'מצאו בעל מקצוע אמין וקבעו כמה אתם מוכנים לשלם.',
    createTitle: 'פרסום עבודה', title: 'מה צריך לתקן?', description: 'תיאור העבודה', category: 'קטגוריה', city: 'עיר', address: 'כתובת מדויקת', district: 'מחוז (לא חובה)', price: 'הצעת מחיר (S/)', payment: 'אמצעי תשלום', cash: 'מזומן', digital: 'דיגיטלי', publish: 'פרסום הבקשה',
    yourJobs: 'הבקשות שלך', emptyJobs: 'עדיין לא פרסמת בקשות.', searching: 'מחפשים בעלי מקצוע', pending: 'ממתינים לאישור שלך', confirmed: 'בעל המקצוע אושר', en_route: 'בדרך', arrived: 'הגיע', in_progress: 'העבודה מתבצעת', awaiting_customer_approval: 'ממתינים לאישור שלך', completed: 'הושלם', cancelled: 'בוטל', disputed: 'במחלוקת', expired: 'פג תוקף', published: 'פורסם',
    priorityTitle: 'בעל מקצוע הסכים למחיר שלך', priorityText: 'בדוק את הפרופיל. ההזמנה תיווצר רק אחרי האישור שלך.', approve: 'אישור בעל המקצוע', reject: 'דחייה והצגת הבא בתור', timeLeft: 'זמן שנותר',
    providerTitle: 'עבודות באזור שלך', providerIntro: 'קבל רק עבודות שמתאימות לניסיון ולאזור השירות שלך.', online: 'זמין לעבודות', offline: 'לא זמין', noJobs: 'אין כרגע עבודות מתאימות.', takePriority: 'קבלת המחיר ובקשת קדימות', queued: 'אתה בתור. המתן לתורך.', priority: 'קיבלת קדימות; ממתינים לתשובת הלקוח.', withdraw: 'ביטול הבקשה שלי', startRoute: 'סמן בדרך', markArrived: 'אישור הגעה', startWork: 'התחלת עבודה', finishWork: 'סיום עבודה',
    application: 'הצעת שירותים', applyTitle: 'בקשה להצטרף כבעל מקצוע', applyText: 'הצוות יבדוק את הפרטים לפני פתיחת האפשרות לקבל עבודות.', headline: 'תחום ההתמחות', bio: 'ניסיון ותיאור', sendApplication: 'שליחת בקשה', applicationPending: 'הבקשה שלך ממתינה לבדיקה.', verified: 'בעל מקצוע מאומת', pendingVerify: 'הפרופיל בבדיקה',
    exactLocationNote: 'הכתובת המדויקת תשותף רק לאחר אישור ההזמנה.', digitalNotice: 'התשלום הדיגיטלי מוכן בקוד, אך יופעל רק לאחר אישור והגדרת Mercado Pago Marketplace. לא יתבצע חיוב לפני כן.', cashReport: 'אישור קבלת מזומן', cashConfirm: 'אישור תשלום במזומן', cashWaiting: 'בעל המקצוע דיווח שקיבל את המזומן.', paymentPending: 'אפשר לשלם לאחר סיום העבודה ואישור ההשלמה.', completion: 'אישור סיום העבודה', cancel: 'ביטול הבקשה',
    loading: 'טוען נתונים…', saving: 'שומר…', retry: 'נסה שוב', refresh: 'רענון', profile: 'פרופיל', language: 'שפה', welcomeAccount: 'מחובר בתור', noAddress: 'יש להזין כתובת מדויקת.', error: 'לא ניתן להשלים את הפעולה.', jobCreated: 'הבקשה פורסמה. בעלי מקצוע מתאימים יכולים לראות אותה.',
  },
};

const CATEGORY_ICON: Record<string, string> = { plumbing: 'wrench', electricity: 'zap', repairs: 'toolbox', cleaning: 'spray', painting: 'paintbrush', gardening: 'leaf', moving: 'package', 'appliance-repair': 'settings' };
let C: any = getActivePalette();
const NEXT_PROVIDER_STATUS: Partial<Record<JobStatus, JobStatus>> = { confirmed: 'en_route', en_route: 'arrived', arrived: 'in_progress', in_progress: 'awaiting_customer_approval' };

function money(value: number) {
  return `S/ ${Number(value).toFixed(2)}`;
}

function statusLabel(status: JobStatus, copy: Copy) {
  return copy[status] ?? status;
}

function paymentStatusLabel(status: string, locale: Locale) {
  const labels: Record<Locale, Record<string, string>> = {
    es: { created: 'Pago creado', pending: 'Pago pendiente', approved: 'Pago aprobado', rejected: 'Pago rechazado', refunded: 'Pago reembolsado', charged_back: 'Contracargo / disputa' },
    en: { created: 'Payment created', pending: 'Payment pending', approved: 'Payment approved', rejected: 'Payment rejected', refunded: 'Payment refunded', charged_back: 'Chargeback / payment dispute' },
    he: { created: 'התשלום נוצר', pending: 'התשלום ממתין', approved: 'התשלום אושר', rejected: 'התשלום נדחה', refunded: 'התשלום הוחזר', charged_back: 'הכחשת עסקה / מחלוקת' },
  };
  return labels[locale][status] ?? status;
}

function UiCard({ children }: { children: React.ReactNode }) {
  return <View style={styles.card}>{children}</View>;
}

function UiButton({ label, onPress, disabled = false, secondary = false, busy = false }: {
  label: string; onPress: () => void; disabled?: boolean; secondary?: boolean; busy?: boolean;
}) {
  return (
    <Pressable accessibilityRole="button" disabled={disabled || busy} onPress={onPress}
      style={({ pressed }) => [styles.button, secondary && styles.buttonSecondary, (disabled || busy) && styles.buttonDisabled, pressed && styles.pressed]}>
      {busy && !disabled ? <ActivityIndicator color={secondary ? C.primary : C.surface} size="small" /> : <Text style={[styles.buttonText, secondary && styles.buttonTextSecondary]}>{label}</Text>}
    </Pressable>
  );
}

function UiField({ label, value, onChangeText, placeholder, multiline = false, keyboardType = 'default', onEdited, rtl = false }: {
  label: string; value: string; onChangeText: (value: string) => void; placeholder?: string; multiline?: boolean;
  keyboardType?: 'default' | 'decimal-pad'; onEdited?: () => void; rtl?: boolean;
}) {
  return (
    <View style={styles.field}>
      <Text style={[styles.label, rtl && styles.textRtl]}>{label}</Text>
      <TextInput accessibilityLabel={label} value={value} onChangeText={(next) => { onChangeText(next); onEdited?.(); }}
        placeholder={placeholder} placeholderTextColor={C.inkSubtle} keyboardType={keyboardType} multiline={multiline}
        textAlignVertical={multiline ? 'top' : 'center'} style={[styles.input, multiline && styles.inputMultiline, rtl && styles.textRtl]} />
    </View>
  );
}

export function LiveMarketplace({ session, locale, onLocaleChange, themeMode, onThemeModeChange, onSignOut }: {
  session: Session;
  locale: Locale;
  onLocaleChange: (locale: Locale) => void;
  themeMode: ThemeMode;
  onThemeModeChange: (mode: ThemeMode) => void;
  onSignOut: () => void;
}) {
  const copy = COPY[locale];
  const rtl = locale === 'he';
  const userId = session.user.id;
  const userEmail = session.user.email ?? '';
  const client = useMemo(() => requireSupabase(), []);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [roles, setRoles] = useState<AppRole[]>(['customer']);
  const [profileName, setProfileName] = useState(session.user.user_metadata?.full_name ?? '');
  const [categories, setCategories] = useState<Category[]>([]);
  const [customerJobs, setCustomerJobs] = useState<JobRow[]>([]);
  const [providerJobs, setProviderJobs] = useState<JobRow[]>([]);
  const [myProviderJobs, setMyProviderJobs] = useState<JobRow[]>([]);
  const [myCandidates, setMyCandidates] = useState<CandidateRow[]>([]);
  const [providerProfile, setProviderProfile] = useState<any>(null);
  const [applicationPending, setApplicationPending] = useState(false);
  const [candidate, setCandidate] = useState<CandidateRow | null>(null);
  const [candidateProvider, setCandidateProvider] = useState<ProviderCard | null>(null);
  const [bookings, setBookings] = useState<BookingRow[]>([]);
  const [payments, setPayments] = useState<PaymentRow[]>([]);
  const [activeTab, setActiveTab] = useState<'customer' | 'provider' | 'apply' | 'admin' | 'chat' | 'disputes'>('customer');
  const [selectedCategoryId, setSelectedCategoryId] = useState('');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [city, setCity] = useState('Cusco');
  const [address, setAddress] = useState('');
  const [district, setDistrict] = useState('');
  const [price, setPrice] = useState('');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('cash');
  const [jobCoordinates, setJobCoordinates] = useState<Coordinates | null>(null);
  const [providerCoordinates, setProviderCoordinates] = useState<Coordinates | null>(null);
  const [providerHeadline, setProviderHeadline] = useState('');
  const [providerBio, setProviderBio] = useState('');
  const [remainingSeconds, setRemainingSeconds] = useState(0);
  const profileLoadedRef = useRef(false);

  const hasProviderRole = roles.includes('provider');
  const hasAdminRole = roles.includes('admin');

  const loadData = useCallback(async () => {
    setError('');
    try {
      const [profileResult, roleResult, categoryResult, applicationResult] = await Promise.all([
        client.from('profiles').select('full_name,city,preferred_language').eq('id', userId).maybeSingle(),
        client.from('user_roles').select('role').eq('user_id', userId),
        client.from('categories').select('id,slug,name_es,name_en,name_he,icon,requires_license').eq('is_active', true).order('sort_order'),
        client.from('provider_applications').select('id,status').eq('provider_id', userId).order('created_at', { ascending: false }).limit(1),
      ]);
      if (profileResult.error) throw profileResult.error;
      if (roleResult.error) throw roleResult.error;
      if (categoryResult.error) throw categoryResult.error;
      if (applicationResult.error && !String(applicationResult.error.message).includes('permission')) throw applicationResult.error;

      const nextRoles = (roleResult.data ?? []).map((row: { role: AppRole }) => row.role);
      setRoles(nextRoles.length ? nextRoles : ['customer']);
      if (profileResult.data) {
        setProfileName(profileResult.data.full_name || session.user.user_metadata?.full_name || '');
        if (!profileLoadedRef.current && profileResult.data.city) setCity(profileResult.data.city);
        profileLoadedRef.current = true;
      }
      const nextCategories = (categoryResult.data ?? []) as Category[];
      setCategories(nextCategories);
      setSelectedCategoryId((current) => current || nextCategories[0]?.id || '');
      setApplicationPending(applicationResult.data?.[0]?.status === 'pending');

      const customerResult = await client.from('jobs')
        .select('id,title,description,category_id,offered_price,currency,city,region,status,payment_method,created_at,active_candidate_id,approval_deadline,assigned_provider_id')
        .eq('customer_id', userId).order('created_at', { ascending: false }).limit(30);
      if (customerResult.error) throw customerResult.error;
      setCustomerJobs((customerResult.data ?? []) as JobRow[]);

      if (nextRoles.includes('provider')) {
        const [providerProfileResult, availableResult, mineResult] = await Promise.all([
          client.from('provider_profiles').select('user_id,display_name,headline,bio,approval_state,accepting_jobs,service_radius_km,rating,review_count,completed_jobs').eq('user_id', userId).maybeSingle(),
          client.from('jobs').select('id,title,description,category_id,offered_price,currency,city,region,status,payment_method,created_at,active_candidate_id,approval_deadline,assigned_provider_id').in('status', ['published', 'searching', 'candidate_pending']).order('created_at', { ascending: false }).limit(40),
          client.from('jobs').select('id,title,description,category_id,offered_price,currency,city,region,status,payment_method,created_at,active_candidate_id,approval_deadline,assigned_provider_id').eq('assigned_provider_id', userId).order('created_at', { ascending: false }).limit(20),
        ]);
        const ownCandidatesResult = await client.from('job_candidates').select('id,job_id,provider_id,queue_position,expires_at,status').eq('provider_id', userId).in('status', ['priority', 'queued']).order('accepted_at', { ascending: false });
        if (ownCandidatesResult.error) throw ownCandidatesResult.error;
        setMyCandidates((ownCandidatesResult.data ?? []) as CandidateRow[]);
        if (providerProfileResult.error) throw providerProfileResult.error;
        if (availableResult.error) throw availableResult.error;
        if (mineResult.error) throw mineResult.error;
        setProviderProfile(providerProfileResult.data);
        setProviderJobs((availableResult.data ?? []) as JobRow[]);
        setMyProviderJobs((mineResult.data ?? []) as JobRow[]);
      } else {
        setProviderProfile(null);
        setProviderJobs([]);
        setMyProviderJobs([]);
        setMyCandidates([]);
      }

      const pendingJob = (customerResult.data ?? []).find((item: JobRow) => item.status === 'candidate_pending' && item.active_candidate_id);
      if (pendingJob?.active_candidate_id) {
        const candidateResult = await client.from('job_candidates').select('id,provider_id,queue_position,expires_at,status').eq('id', pendingJob.active_candidate_id).maybeSingle();
        if (candidateResult.error) throw candidateResult.error;
        const nextCandidate = candidateResult.data as CandidateRow | null;
        setCandidate(nextCandidate);
        if (nextCandidate) {
          const providerResult = await client.from('provider_profiles').select('user_id,display_name,headline,rating,review_count,completed_jobs').eq('user_id', nextCandidate.provider_id).maybeSingle();
          if (providerResult.error) throw providerResult.error;
          setCandidateProvider(providerResult.data as ProviderCard | null);
        } else {
          setCandidateProvider(null);
        }
      } else {
        setCandidate(null);
        setCandidateProvider(null);
      }

      const bookingQuery = nextRoles.includes('provider')
        ? client.from('bookings').select('id,job_id,customer_id,provider_id,agreed_price,status').or(`customer_id.eq.${userId},provider_id.eq.${userId}`).order('created_at', { ascending: false }).limit(30)
        : client.from('bookings').select('id,job_id,customer_id,provider_id,agreed_price,status').eq('customer_id', userId).order('created_at', { ascending: false }).limit(30);
      const bookingResult = await bookingQuery;
      if (bookingResult.error) throw bookingResult.error;
      const nextBookings = (bookingResult.data ?? []) as BookingRow[];
      setBookings(nextBookings);
      if (nextBookings.length) {
        const paymentResult = await client.from('payments').select('id,booking_id,method,status,platform_fee,gross_amount').in('booking_id', nextBookings.map((item) => item.id));
        if (paymentResult.error) throw paymentResult.error;
        setPayments((paymentResult.data ?? []) as PaymentRow[]);
      } else {
        setPayments([]);
      }
    } catch (caught) {
      const message = caught instanceof Error ? caught.message : copy.error;
      setError(message);
    } finally {
      setLoading(false);
    }
  }, [client, userId, session.user.user_metadata?.full_name, copy.error]);

  useEffect(() => {
    void loadData();
    const channel = client.channel(`worknow-user-${userId}`)
      .on('postgres_changes', { event: '*', schema: 'public', table: 'jobs' }, () => { void loadData(); })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'job_candidates' }, () => { void loadData(); })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'bookings' }, () => { void loadData(); })
      .on('postgres_changes', { event: '*', schema: 'public', table: 'payments' }, () => { void loadData(); })
      .subscribe();
    const refreshTimer = setInterval(() => { void loadData(); }, 30000);
    return () => {
      clearInterval(refreshTimer);
      void client.removeChannel(channel);
    };
  }, [client, userId, loadData]);

  useEffect(() => {
    void registerPushDevice(userId).catch((caught) => {
      // Push setup is optional until EAS credentials and device permissions are configured.
      console.info('WORKNOW push registration is not active on this device.', caught instanceof Error ? caught.message : '');
    });
  }, [userId]);

  useEffect(() => {
    const deadline = candidate?.expires_at;
    if (!deadline) { setRemainingSeconds(0); return; }
    const tick = () => setRemainingSeconds(Math.max(0, Math.ceil((new Date(deadline).getTime() - Date.now()) / 1000)));
    tick();
    const timer = setInterval(tick, 1000);
    return () => clearInterval(timer);
  }, [candidate?.expires_at]);

  useEffect(() => {
    if (hasProviderRole && activeTab === 'apply') setActiveTab('provider');
    if (!hasProviderRole && activeTab === 'provider') setActiveTab('customer');
    if (!hasAdminRole && activeTab === 'admin') setActiveTab('customer');
  }, [hasProviderRole, hasAdminRole, activeTab]);

  const runAction = async (action: () => Promise<unknown>, successMessage?: string) => {
    setSaving(true);
    setError('');
    setNotice('');
    try {
      await action();
      if (successMessage) setNotice(successMessage);
      await loadData();
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : copy.error);
    } finally {
      setSaving(false);
    }
  };

  const submitJob = async () => {
    const amount = Number(price.replace(',', '.'));
    if (!title.trim() || title.trim().length < 4 || description.trim().length < 10 || !selectedCategoryId || !address.trim() || !Number.isFinite(amount) || amount <= 0) {
      setError(!address.trim() ? copy.noAddress : 'Completa el título, la descripción, la categoría y una oferta válida.');
      return;
    }
    await runAction(async () => {
      await createJob({
        categoryId: selectedCategoryId,
        title: title.trim(),
        description: description.trim(),
        offeredPrice: amount,
        paymentMethod,
        city: city.trim() || 'Cusco',
        region: city.trim() || 'Cusco',
        addressLine: address.trim(),
        district: district.trim() || undefined,
        latitude: jobCoordinates?.latitude,
        longitude: jobCoordinates?.longitude,
      });
      setTitle(''); setDescription(''); setAddress(''); setDistrict(''); setPrice(''); setJobCoordinates(null);
    }, copy.jobCreated);
  };

  const submitProviderApplication = async () => {
    if (!providerHeadline.trim() || !providerBio.trim() || !selectedCategoryId) {
      setError('Completa tu especialidad, experiencia y categoría.');
      return;
    }
    await runAction(async () => {
      const { error: insertError } = await client.from('provider_applications').insert({
        provider_id: userId,
        headline: providerHeadline.trim(),
        bio: providerBio.trim(),
        requested_categories: [selectedCategoryId],
        status: 'pending',
      });
      if (insertError) throw insertError;
      setApplicationPending(true);
    }, copy.applicationPending);
  };

  const updateAvailability = async (enabled: boolean) => {
    if (!providerProfile || providerProfile.approval_state !== 'verified') return;
    await runAction(async () => {
      const { error: updateError } = await client.from('provider_profiles').update({ accepting_jobs: enabled }).eq('user_id', userId);
      if (updateError) throw updateError;
    });
  };

  const connectMercadoPago = async () => {
    setSaving(true); setError(''); setNotice('');
    try {
      const authorizationUrl = await startMercadoPagoConnection(client);
      await Linking.openURL(authorizationUrl);
      setNotice(locale === 'he' ? 'המשך את חיבור Mercado Pago בדפדפן.' : locale === 'en' ? 'Continue Mercado Pago authorization in your browser.' : 'Continúa la autorización de Mercado Pago en el navegador.');
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : copy.error);
    } finally { setSaving(false); }
  };

  const openDigitalCheckout = async (bookingId: string) => {
    setSaving(true); setError(''); setNotice('');
    try {
      const checkoutUrl = await createMercadoPagoCheckout(client, bookingId);
      await Linking.openURL(checkoutUrl);
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : copy.error);
    } finally { setSaving(false); }
  };

  const jobCategoryName = (id: string) => {
    const item = categories.find((categoryItem) => categoryItem.id === id);
    return item ? (locale === 'he' ? item.name_he : locale === 'en' ? item.name_en : item.name_es) : 'Servicio';
  };



  if (loading) {
    return <SafeAreaView style={styles.safe}><StatusBar barStyle={getActiveTheme() === 'dark' ? 'light-content' : 'dark-content'} /><View style={styles.loading}><ActivityIndicator size="large" color={C.primary} /><Text style={styles.muted}>{copy.loading}</Text></View></SafeAreaView>;
  }

  return (
    <SafeAreaView style={styles.safe}>
      <StatusBar barStyle="dark-content" />
      <View style={[styles.shell, rtl && styles.rtl]}>
        <View style={styles.header}>
          <View style={styles.brandRow}>
            <View style={styles.brandMark}><Text style={styles.brandMarkText}>W</Text></View>
            <View><Text style={styles.brandName}>WORKNOW</Text><Text style={styles.brandSub}>{copy.brandSub}</Text></View>
          </View>
          <View style={styles.headerActions}>
            <Pressable accessibilityRole="button" accessibilityLabel={locale === 'he' ? 'שינוי מראה' : locale === 'en' ? 'Change appearance' : 'Cambiar apariencia'} onPress={() => onThemeModeChange(themeMode === 'system' ? 'light' : themeMode === 'light' ? 'dark' : 'system')} style={styles.themeButton}>
              <Icon name="settings" size={15} color={C.primary} />
              <Text style={styles.langText}>{themeMode === 'system' ? 'AUTO' : themeMode.toUpperCase()}</Text>
            </Pressable>
            <Pressable accessibilityRole="button" onPress={() => onLocaleChange(locale === 'es' ? 'en' : locale === 'en' ? 'he' : 'es')} style={styles.langButton}><Text style={styles.langText}>{locale.toUpperCase()}</Text></Pressable>
            <Pressable accessibilityRole="button" onPress={onSignOut} style={styles.signOutButton}><Icon name="log-out" size={17} color={C.danger} /></Pressable>
          </View>
        </View>
        <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
          <View style={styles.welcome}>
            <View style={{ flex: 1, gap: 6 }}><Text style={styles.eyebrow}>{copy.welcomeAccount}</Text><Text style={[styles.pageTitle, rtl && styles.textRtl]}>{profileName || userEmail}</Text><Text style={[styles.muted, rtl && styles.textRtl]}>{copy.intro}</Text></View>
            <View style={styles.avatar}><Icon name="user" size={22} color={C.primary} /></View>
          </View>
          {error ? <View style={styles.errorBox}><Icon name="alert-circle" color={C.danger} size={18} /><Text style={styles.errorText}>{error}</Text><Pressable onPress={() => setError('')}><Icon name="x" color={C.danger} size={16} /></Pressable></View> : null}
          {notice ? <View style={styles.noticeBox}><Icon name="check-circle" color={C.success} size={18} /><Text style={styles.noticeText}>{notice}</Text></View> : null}
          <View style={styles.tabs}>
            <Pressable onPress={() => setActiveTab('customer')} style={[styles.tab, activeTab === 'customer' && styles.tabActive]}><Text style={[styles.tabText, activeTab === 'customer' && styles.tabTextActive]}>{copy.customer}</Text></Pressable>
            {hasProviderRole ? <Pressable onPress={() => setActiveTab('provider')} style={[styles.tab, activeTab === 'provider' && styles.tabActive]}><Text style={[styles.tabText, activeTab === 'provider' && styles.tabTextActive]}>{copy.provider}</Text></Pressable> : null}
            {!hasProviderRole ? <Pressable onPress={() => setActiveTab('apply')} style={[styles.tab, activeTab === 'apply' && styles.tabActive]}><Text style={[styles.tabText, activeTab === 'apply' && styles.tabTextActive]}>{copy.application}</Text></Pressable> : null}
            <Pressable onPress={() => setActiveTab('chat')} style={[styles.tab, activeTab === 'chat' && styles.tabActive]}><Text style={[styles.tabText, activeTab === 'chat' && styles.tabTextActive]}>{locale === 'he' ? 'הודעות' : locale === 'en' ? 'Messages' : 'Mensajes'}</Text></Pressable>
            <Pressable onPress={() => setActiveTab('disputes')} style={[styles.tab, activeTab === 'disputes' && styles.tabActive]}><Text style={[styles.tabText, activeTab === 'disputes' && styles.tabTextActive]}>{locale === 'he' ? 'דיווחים' : locale === 'en' ? 'Reports' : 'Reportes'}</Text></Pressable>
            {hasAdminRole ? <Pressable onPress={() => setActiveTab('admin')} style={[styles.tab, activeTab === 'admin' && styles.tabActive]}><Text style={[styles.tabText, activeTab === 'admin' && styles.tabTextActive]}>{locale === 'he' ? 'ניהול' : locale === 'en' ? 'Admin' : 'Administración'}</Text></Pressable> : null}
          </View>

          {activeTab === 'admin' && hasAdminRole ? <AdminDashboard client={client} locale={locale} onRefresh={loadData} /> : null}
          {activeTab === 'chat' ? <BookingChat client={client} bookings={bookings} userId={userId} locale={locale} /> : null}
          {activeTab === 'disputes' ? <BookingDisputes client={client} bookings={bookings} userId={userId} locale={locale} onSubmitted={loadData} /> : null}

          {activeTab === 'customer' ? (
            <View style={styles.stack}>
              <UiCard>
                <Text style={styles.cardTitle}>{copy.createTitle}</Text>
                <UiField rtl={rtl} onEdited={() => setError('')} label={copy.title} value={title} onChangeText={setTitle} placeholder="Ej. Reparar un grifo" />
                <Text style={styles.label}>{copy.category}</Text>
                <View style={styles.categoryGrid}>
                  {categories.map((item) => {
                    const name = locale === 'he' ? item.name_he : locale === 'en' ? item.name_en : item.name_es;
                    return <Pressable key={item.id} onPress={() => setSelectedCategoryId(item.id)} style={[styles.categoryChip, selectedCategoryId === item.id && styles.categoryChipSelected]}><Icon name={(CATEGORY_ICON[item.slug] ?? 'wrench') as any} size={16} color={selectedCategoryId === item.id ? C.surface : C.primary} /><Text style={[styles.categoryChipText, selectedCategoryId === item.id && styles.categoryChipTextSelected]}>{name}</Text></Pressable>;
                  })}
                </View>
                <UiField rtl={rtl} onEdited={() => setError('')} label={copy.description} value={description} onChangeText={setDescription} placeholder="Describe el problema, medidas y detalles…" multiline />
                <View style={styles.twoCols}><View style={{ flex: 1 }}><UiField rtl={rtl} onEdited={() => setError('')} label={copy.city} value={city} onChangeText={setCity} placeholder="Cusco" /></View><View style={{ flex: 1 }}><UiField rtl={rtl} onEdited={() => setError('')} label={copy.district} value={district} onChangeText={setDistrict} placeholder="Centro Histórico" /></View></View>
                <UiField rtl={rtl} onEdited={() => setError('')} label={copy.address} value={address} onChangeText={setAddress} placeholder="Calle, número, referencia" />
                <Text style={styles.helper}>{copy.exactLocationNote}</Text>
                <LocationPicker locale={locale} value={jobCoordinates} onChange={setJobCoordinates} label={locale === 'he' ? 'סמן את מיקום העבודה' : locale === 'en' ? 'Pin the job location' : 'Marcar ubicación del trabajo'} />
                <View style={styles.twoCols}><View style={{ flex: 1 }}><UiField rtl={rtl} onEdited={() => setError('')} label={copy.price} value={price} onChangeText={setPrice} placeholder="80.00" keyboardType="decimal-pad" /></View><View style={{ flex: 1, gap: 7 }}><Text style={styles.label}>{copy.payment}</Text><View style={styles.paymentToggle}><Pressable onPress={() => setPaymentMethod('cash')} style={[styles.paymentChoice, paymentMethod === 'cash' && styles.paymentChoiceActive]}><Text style={[styles.paymentChoiceText, paymentMethod === 'cash' && styles.paymentChoiceTextActive]}>{copy.cash}</Text></Pressable><Pressable onPress={() => setPaymentMethod('digital')} style={[styles.paymentChoice, paymentMethod === 'digital' && styles.paymentChoiceActive]}><Text style={[styles.paymentChoiceText, paymentMethod === 'digital' && styles.paymentChoiceTextActive]}>{copy.digital}</Text></Pressable></View></View></View>
                {paymentMethod === 'digital' ? <Text style={styles.helperWarning}>{copy.digitalNotice}</Text> : null}
                <UiButton disabled={saving} label={copy.publish} onPress={() => void submitJob()} />
              </UiCard>

              <View style={styles.sectionHeading}><Text style={styles.cardTitle}>{copy.yourJobs}</Text><Pressable accessibilityRole="button" onPress={() => void loadData()} style={styles.refreshButton}><Icon name="refresh" color={C.primary} size={15} /><Text style={styles.refreshText}>{copy.refresh}</Text></Pressable></View>
              {customerJobs.length === 0 ? <UiCard><Text style={styles.muted}>{copy.emptyJobs}</Text></UiCard> : customerJobs.map((item) => {
                const active = item.active_candidate_id && item.status === 'candidate_pending';
                const booking = bookings.find((row) => row.job_id === item.id);
                const payment = booking ? payments.find((row) => row.booking_id === booking.id) : undefined;
                const isCurrentCandidate = active && candidate?.id === item.active_candidate_id;
                return <UiCard key={item.id}>
                  <View style={styles.jobCardHeader}><View style={{ flex: 1, gap: 3 }}><Text style={styles.cardTitle}>{item.title}</Text><Text style={styles.helper}>{jobCategoryName(item.category_id)} · {item.city}</Text></View><Text style={styles.price}>{money(item.offered_price)}</Text></View>
                  <View style={styles.statusLine}><View style={[styles.statusDot, item.status === 'completed' ? styles.statusDotGreen : item.status === 'candidate_pending' ? styles.statusDotAmber : styles.statusDotBlue]} /><Text style={styles.statusText}>{statusLabel(item.status, copy)}</Text></View>
                  {isCurrentCandidate && candidateProvider ? <View style={styles.candidateBox}>
                    <Text style={styles.cardTitle}>{copy.priorityTitle}</Text><Text style={styles.helper}>{copy.priorityText}</Text>
                    <View style={styles.providerCard}><View style={styles.providerInitial}><Icon name="user" size={20} color={C.primary} /></View><View style={{ flex: 1, gap: 3 }}><Text style={styles.providerName}>{candidateProvider.display_name}</Text><Text style={styles.helper}>{candidateProvider.headline ?? copy.verified}</Text><Text style={styles.helper}>★ {Number(candidateProvider.rating).toFixed(1)} · {candidateProvider.completed_jobs} trabajos · {candidateProvider.review_count} reseñas</Text></View></View>
                    <Text style={styles.timer}>{copy.timeLeft}: {Math.floor(remainingSeconds / 60)}:{String(remainingSeconds % 60).padStart(2, '0')}</Text>
                    <UiButton disabled={saving} label={copy.approve} onPress={() => void runAction(() => approveJobCandidate(item.id), copy.confirmed)} />
                    <UiButton disabled={saving} label={copy.reject} secondary onPress={() => void runAction(() => rejectJobCandidate(item.id))} />
                  </View> : null}
                  {item.status === 'awaiting_customer_approval' ? <UiButton disabled={saving} label={copy.completion} onPress={() => void runAction(() => confirmJobCompletion(item.id), copy.completed)} /> : null}
                  {booking && payment?.method === 'cash' && payment.status === 'cash_reported' ? <UiButton disabled={saving} label={copy.cashConfirm} onPress={() => void runAction(() => confirmCashPayment(booking.id))} /> : null}
                  {booking && payment?.method === 'digital' ? <>
                    <Text style={styles.helper}>{paymentStatusLabel(payment.status, locale)}</Text>
                    {booking.status !== 'completed' && ['created', 'pending'].includes(payment.status) ? <Text style={styles.helperWarning}>{copy.paymentPending}</Text> : null}
                    {booking.status === 'completed' && ['created', 'pending', 'rejected'].includes(payment.status) ? <UiButton disabled={saving} label={locale === 'he' ? 'המשך לתשלום Mercado Pago' : locale === 'en' ? 'Continue to Mercado Pago' : 'Continuar a Mercado Pago'} onPress={() => void openDigitalCheckout(booking.id)} /> : null}
                  </> : null}
                  {['published', 'searching', 'candidate_pending'].includes(item.status) ? <UiButton disabled={saving} label={copy.cancel} secondary onPress={() => void runAction(() => cancelJob(item.id, 'Cancelado por el cliente'))} /> : null}
                </UiCard>;
              })}
            </View>
          ) : null}

          {activeTab === 'apply' ? (
            <View style={styles.stack}><UiCard>
              <Text style={styles.cardTitle}>{applicationPending ? copy.applicationPending : copy.applyTitle}</Text>
              <Text style={styles.helper}>{copy.applyText}</Text>
              {!applicationPending ? <>
                <UiField rtl={rtl} onEdited={() => setError('')} label={copy.headline} value={providerHeadline} onChangeText={setProviderHeadline} placeholder="Plomero, electricista, limpieza…" />
                <Text style={styles.label}>{copy.category}</Text>
                <View style={styles.categoryGrid}>{categories.map((item) => <Pressable key={item.id} onPress={() => setSelectedCategoryId(item.id)} style={[styles.categoryChip, selectedCategoryId === item.id && styles.categoryChipSelected]}><Text style={[styles.categoryChipText, selectedCategoryId === item.id && styles.categoryChipTextSelected]}>{locale === 'es' ? item.name_es : locale === 'he' ? item.name_he : item.name_en}</Text></Pressable>)}</View>
                <UiField rtl={rtl} onEdited={() => setError('')} label={copy.bio} value={providerBio} onChangeText={setProviderBio} placeholder="Años de experiencia, zonas y servicios…" multiline />
                <UiButton disabled={saving} label={copy.sendApplication} onPress={() => void submitProviderApplication()} />
              </> : <View style={styles.noticeBox}><Icon name="clock" size={18} color={C.warning} /><Text style={styles.noticeText}>{copy.applicationPending}</Text></View>}
            </UiCard></View>
          ) : null}

          {activeTab === 'provider' ? (
            <View style={styles.stack}>
              {!providerProfile || providerProfile.approval_state !== 'verified' ? <UiCard><Text style={styles.cardTitle}>{copy.pendingVerify}</Text><Text style={styles.helper}>{copy.applyText}</Text><View style={styles.noticeBox}><Icon name="clock" size={17} color={C.warning} /><Text style={styles.noticeText}>{providerProfile?.approval_state ?? 'pending'}</Text></View></UiCard> : <>
                <UiCard>
                  <View style={styles.availabilityRow}><View style={{ flex: 1, gap: 4 }}><Text style={styles.cardTitle}>{copy.providerTitle}</Text><Text style={styles.helper}>{copy.providerIntro}</Text></View><Switch value={Boolean(providerProfile.accepting_jobs)} onValueChange={(value) => void updateAvailability(value)} trackColor={{ true: '#7BD5D4', false: '#BDC9C8' }} thumbColor={providerProfile.accepting_jobs ? C.primary : C.surface} /></View>
                  <Text style={styles.helper}>{providerProfile.accepting_jobs ? copy.online : copy.offline}</Text>
                  <View style={styles.providerStats}><Text style={styles.statValue}>★ {Number(providerProfile.rating).toFixed(1)}</Text><Text style={styles.helper}>{providerProfile.completed_jobs} trabajos completados</Text><Text style={styles.helper}>Radio: {providerProfile.service_radius_km} km</Text></View>
                  <LocationPicker locale={locale} value={providerCoordinates} onChange={(coordinates) => { setProviderCoordinates(coordinates); void runAction(async () => { const { error: locationError } = await client.from('provider_private_locations').upsert({ provider_id: userId, latitude: coordinates.latitude, longitude: coordinates.longitude, accuracy_meters: coordinates.accuracy ?? null, updated_at: new Date().toISOString() }, { onConflict: 'provider_id' }); if (locationError) throw locationError; }, locale === 'he' ? 'המיקום הפרטי עודכן' : locale === 'en' ? 'Private location updated' : 'Ubicación privada actualizada'); }} label={locale === 'he' ? 'עדכן מיקום מקצועי' : locale === 'en' ? 'Update professional location' : 'Actualizar ubicación profesional'} />
                  <UiButton disabled={saving} label={locale === 'he' ? 'חבר חשבון Mercado Pago' : locale === 'en' ? 'Connect Mercado Pago account' : 'Conectar cuenta Mercado Pago'} onPress={() => void connectMercadoPago()} secondary />
                </UiCard>
                {myCandidates.map((item) => <UiCard key={`candidate-${item.id}`}>
                  <View style={styles.jobCardHeader}><Text style={styles.cardTitle}>{item.status === 'priority' ? copy.priority : copy.queued}</Text><Text style={styles.helper}>#{item.queue_position}</Text></View>
                  {item.status === 'priority' ? <UiButton disabled={saving} label={copy.withdraw} secondary onPress={() => void runAction(() => withdrawJobPriority(item.job_id))} /> : null}
                </UiCard>)}
                <Text style={styles.cardTitle}>{copy.providerTitle}</Text>
                {providerJobs.filter((item) => !myCandidates.some((candidateItem) => candidateItem.job_id === item.id)).length === 0 ? <UiCard><Text style={styles.muted}>{copy.noJobs}</Text></UiCard> : providerJobs.filter((item) => !myCandidates.some((candidateItem) => candidateItem.job_id === item.id)).map((item) => <UiCard key={item.id}>
                  <View style={styles.jobCardHeader}><View style={{ flex: 1, gap: 4 }}><Text style={styles.cardTitle}>{item.title}</Text><Text style={styles.helper}>{jobCategoryName(item.category_id)} · {item.city}</Text></View><Text style={styles.price}>{money(item.offered_price)}</Text></View>
                  <Text style={styles.body}>{item.description}</Text>
                  <Text style={styles.helper}>{item.payment_method === 'cash' ? copy.cash : copy.digital} · {statusLabel(item.status, copy)}</Text>
                  <UiButton disabled={saving || !providerProfile.accepting_jobs} label={copy.takePriority} onPress={() => void runAction(async () => { const result = await claimJobPriority(item.id); setNotice(result.result === 'queued' ? copy.queued : copy.priority); return result; })} />
                </UiCard>)}
                {myProviderJobs.map((item) => <UiCard key={`mine-${item.id}`}>
                  <Text style={styles.cardTitle}>{item.title}</Text><Text style={styles.helper}>{money(item.offered_price)} · {statusLabel(item.status, copy)}</Text>
                  {NEXT_PROVIDER_STATUS[item.status] ? <UiButton disabled={saving} label={copy[NEXT_PROVIDER_STATUS[item.status] as string] ? copy[NEXT_PROVIDER_STATUS[item.status] as string] : copy.startWork} onPress={() => void runAction(() => advanceJobStatus(item.id, NEXT_PROVIDER_STATUS[item.status] as any))} /> : null}
                  {item.status === 'completed' && bookings.some((booking) => booking.job_id === item.id) ? (() => {
                    const booking = bookings.find((row) => row.job_id === item.id)!;
                    const payment = payments.find((row) => row.booking_id === booking.id);
                    return payment?.method === 'cash' && payment.status === 'created' ? <UiButton disabled={saving} label={copy.cashReport} onPress={() => void runAction(() => reportCashPayment(booking.id))} /> : null;
                  })() : null}
                </UiCard>)}
              </>}
            </View>
          ) : null}

          <View style={styles.footer}><Text style={styles.footerBrand}>WORKNOW Perú</Text><Text style={styles.helper}>{userEmail}</Text></View>
        </ScrollView>
      </View>
    </SafeAreaView>
  );
}

let cachedStyles: any;
let cachedStyleTheme = '';
function getCachedStyles() {
  const palette = getActivePalette();
  const key = palette.canvas;
  if (!cachedStyles || cachedStyleTheme !== key) {
    C = palette;
    cachedStyles = StyleSheet.create(withFonts({
  safe: { flex: 1, backgroundColor: C.canvas },
  shell: { flex: 1, width: '100%', maxWidth: 1100, alignSelf: 'center' },
  rtl: { direction: 'rtl' },
  textRtl: { textAlign: 'right', writingDirection: 'rtl' },
  header: { minHeight: 72, paddingHorizontal: 20, paddingVertical: 12, backgroundColor: C.surface, borderBottomWidth: 1, borderBottomColor: C.border, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  brandRow: { flexDirection: 'row', gap: 11, alignItems: 'center' },
  brandMark: { width: 42, height: 42, borderRadius: 13, backgroundColor: C.primary, alignItems: 'center', justifyContent: 'center' },
  brandMarkText: { color: C.surface, fontSize: 22, fontWeight: '700' },
  brandName: { color: C.ink, fontSize: 16, fontWeight: '700', letterSpacing: 1.3 },
  brandSub: { color: C.inkSubtle, fontSize: 10, marginTop: 3 },
  headerActions: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  langButton: { minWidth: 40, height: 38, borderRadius: 10, borderWidth: 1, borderColor: C.border, alignItems: 'center', justifyContent: 'center' },
  themeButton: { minWidth: 72, height: 38, paddingHorizontal: 8, borderRadius: 10, borderWidth: 1, borderColor: C.border, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 5 },
  langText: { color: C.primary, fontSize: 11, fontWeight: '700' },
  signOutButton: { width: 40, height: 38, borderRadius: 10, borderWidth: 1, borderColor: C.border, alignItems: 'center', justifyContent: 'center' },
  content: { padding: 20, paddingBottom: 50, gap: 17 },
  welcome: { flexDirection: 'row', alignItems: 'center', gap: 14, paddingVertical: 8 },
  eyebrow: { color: C.primary, fontSize: 10, fontWeight: '700', letterSpacing: 1 },
  pageTitle: { color: C.ink, fontSize: 25, fontWeight: '700' },
  muted: { color: C.inkMuted, fontSize: 12, lineHeight: 18 },
  avatar: { width: 48, height: 48, borderRadius: 16, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  tabs: { flexDirection: 'row', flexWrap: 'wrap', backgroundColor: C.surfaceMuted, borderRadius: 13, padding: 4, gap: 4 },
  tab: { flex: 1, minWidth: 110, minHeight: 41, borderRadius: 10, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 8 },
  tabActive: { backgroundColor: C.surface, ...tokens.shadow.card },
  tabText: { color: C.inkMuted, fontSize: 12, fontWeight: '600' },
  tabTextActive: { color: C.primary },
  stack: { gap: 14 },
  card: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 21, padding: 19, gap: 13, ...tokens.shadow.card },
  cardTitle: { color: C.ink, fontSize: 16, lineHeight: 22, fontWeight: '700' },
  field: { gap: 7 },
  label: { color: C.ink, fontSize: 11, fontWeight: '700' },
  input: { minHeight: 46, borderWidth: 1, borderColor: C.borderStrong, borderRadius: 13, backgroundColor: C.surface, color: C.ink, paddingHorizontal: 12, fontSize: 13 },
  inputMultiline: { minHeight: 92, paddingTop: 12 },
  twoCols: { flexDirection: 'row', gap: 10, flexWrap: 'wrap' },
  categoryGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 7 },
  categoryChip: { flexDirection: 'row', alignItems: 'center', gap: 7, borderWidth: 1, borderColor: C.border, backgroundColor: C.surface, borderRadius: 11, paddingHorizontal: 10, paddingVertical: 10 },
  categoryChipSelected: { backgroundColor: C.primary, borderColor: C.primary },
  categoryChipText: { color: C.inkMuted, fontSize: 11, fontWeight: '700' },
  categoryChipTextSelected: { color: C.surface },
  helper: { color: C.inkSubtle, fontSize: 10, lineHeight: 15 },
  helperWarning: { color: C.warning, backgroundColor: C.warningSoft, borderRadius: 10, padding: 11, fontSize: 10, lineHeight: 16 },
  paymentToggle: { flexDirection: 'row', gap: 5, padding: 4, borderRadius: 10, backgroundColor: C.surfaceMuted, minHeight: 46 },
  paymentChoice: { flex: 1, borderRadius: 8, alignItems: 'center', justifyContent: 'center' },
  paymentChoiceActive: { backgroundColor: C.surface, ...tokens.shadow.card },
  paymentChoiceText: { color: C.inkMuted, fontSize: 11, fontWeight: '600' },
  paymentChoiceTextActive: { color: C.primary },
  button: { minHeight: 47, backgroundColor: C.primary, borderRadius: 14, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 16, paddingVertical: 11 },
  buttonSecondary: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.borderStrong },
  buttonDisabled: { opacity: 0.55 },
  buttonText: { color: C.surface, fontSize: 12, fontWeight: '700', textAlign: 'center' },
  buttonTextSecondary: { color: C.primary },
  pressed: { opacity: 0.85 },
  sectionHeading: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: 10 },
  refreshButton: { flexDirection: 'row', alignItems: 'center', gap: 6, padding: 7 },
  refreshText: { color: C.primary, fontSize: 11, fontWeight: '600' },
  jobCardHeader: { flexDirection: 'row', alignItems: 'flex-start', gap: 10 },
  price: { color: C.primary, fontSize: 16, fontWeight: '700' },
  statusLine: { flexDirection: 'row', gap: 8, alignItems: 'center', backgroundColor: C.surfaceMuted, padding: 10, borderRadius: 9 },
  statusDot: { width: 8, height: 8, borderRadius: 4 },
  statusDotGreen: { backgroundColor: C.success },
  statusDotAmber: { backgroundColor: C.warning },
  statusDotBlue: { backgroundColor: C.info },
  statusText: { color: C.ink, fontSize: 11, fontWeight: '600' },
  candidateBox: { padding: 12, gap: 10, backgroundColor: C.primarySoft, borderRadius: 13 },
  providerCard: { backgroundColor: C.surface, borderRadius: 12, padding: 12, flexDirection: 'row', alignItems: 'center', gap: 11 },
  providerInitial: { width: 42, height: 42, borderRadius: 13, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  providerName: { color: C.ink, fontSize: 13, fontWeight: '700' },
  timer: { color: C.primary, fontSize: 14, fontWeight: '700', fontVariant: ['tabular-nums'] },
  availabilityRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  providerStats: { flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', gap: 8, borderTopWidth: 1, borderTopColor: C.border, paddingTop: 12 },
  statValue: { color: C.primary, fontWeight: '700', fontSize: 14 },
  body: { color: C.inkMuted, fontSize: 12, lineHeight: 18 },
  errorBox: { backgroundColor: C.dangerSoft, borderRadius: 10, padding: 12, flexDirection: 'row', gap: 8, alignItems: 'center' },
  errorText: { color: C.danger, flex: 1, fontSize: 11, lineHeight: 16 },
  noticeBox: { backgroundColor: C.successSoft, borderRadius: 10, padding: 12, flexDirection: 'row', gap: 8, alignItems: 'center' },
  noticeText: { color: C.ink, flex: 1, fontSize: 11, lineHeight: 17 },
  footer: { alignItems: 'center', paddingVertical: 12, gap: 5 },
  footerBrand: { color: C.ink, fontSize: 12, fontWeight: '700', letterSpacing: 1 },
  loading: { flex: 1, alignItems: 'center', justifyContent: 'center', gap: 12 },
}));
    cachedStyleTheme = key;
  }
  return cachedStyles;
}
const styles: any = new Proxy({}, { get: (_target, property) => getCachedStyles()[property as string] });

