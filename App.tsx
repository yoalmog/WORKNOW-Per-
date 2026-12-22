import '@expo/metro-runtime';
import React, { useEffect, useMemo, useState } from 'react';
import AsyncStorage from '@react-native-async-storage/async-storage';
import {
  ActivityIndicator,
  Alert,
  Pressable,
  SafeAreaView,
  ScrollView,
  StatusBar,
  StyleSheet,
  Switch,
  Text,
  TextInput,
  View,
  useWindowDimensions,
  useColorScheme,
} from 'react-native';
import { Icon, IconName } from './src/components/Icon';
import { AuthScreen } from './src/features/auth/AuthScreens';
import { LiveMarketplace } from './src/features/marketplace/LiveMarketplace';
import { isSupabaseConfigured, supabase } from './src/lib/supabase';
import { signOut } from './src/lib/services/auth';
import type { Session } from '@supabase/supabase-js';
import { tokens } from './src/theme/tokens';
import { getActivePalette, getActiveTheme, setActiveTheme, type ThemeMode } from './src/theme/theme';
import { SearchProfessionalsScreen, CategoriesScreen, ProfessionalProfileScreen, RateServiceScreen, type DesignPro } from './src/features/design/DesignScreens';
import { withFonts, setFontsReady } from './src/theme/fonts';
import { useFonts } from 'expo-font';
import { WixMadeforDisplay_400Regular, WixMadeforDisplay_500Medium, WixMadeforDisplay_600SemiBold, WixMadeforDisplay_700Bold, WixMadeforDisplay_800ExtraBold } from '@expo-google-fonts/wix-madefor-display';
import { InstrumentSans_400Regular, InstrumentSans_500Medium, InstrumentSans_600SemiBold, InstrumentSans_700Bold } from '@expo-google-fonts/instrument-sans';

type Mode = 'customer' | 'provider' | 'admin';
type Locale = 'es' | 'en' | 'he';
type Page = 'home' | 'create' | 'job' | 'profile' | 'search' | 'categories' | 'pro' | 'rate';
type JobStatus =
  | 'searching'
  | 'candidate_pending'
  | 'confirmed'
  | 'en_route'
  | 'arrived'
  | 'in_progress'
  | 'awaiting_customer_approval'
  | 'completed';
type PaymentMethod = 'cash' | 'digital';
type Provider = {
  id: string;
  name: string;
  trade: string;
  rating: number;
  jobs: number;
  distance: string;
  eta: string;
  verified: boolean;
  initials: string;
  tint: string;
};
type Job = {
  id: string;
  title: string;
  description: string;
  category: string;
  price: number;
  city: string;
  paymentMethod: PaymentMethod;
  status: JobStatus;
  activeProvider: Provider | null;
  createdAt: string;
};

let C: any = getActivePalette();
const PROVIDERS: Provider[] = [
  { id: 'pro-1', name: 'Carlos Mendoza', trade: 'Plomero certificado', rating: 4.9, jobs: 186, distance: '1.2 km', eta: '12 min', verified: true, initials: 'CM', tint: '#E4EFE9' },
  { id: 'pro-2', name: 'Luis Quispe', trade: 'Técnico de mantenimiento', rating: 4.8, jobs: 124, distance: '2.4 km', eta: '18 min', verified: true, initials: 'LQ', tint: '#E8EDF7' },
  { id: 'pro-3', name: 'María Flores', trade: 'Servicios para el hogar', rating: 5.0, jobs: 93, distance: '3.1 km', eta: '21 min', verified: true, initials: 'MF', tint: '#F5EDE1' },
];

const CATEGORIES: { name: string; key: string; icon: IconName; helper: string }[] = [
  { name: 'Plomería', key: 'plumbing', icon: 'wrench', helper: 'Grifos, fugas y tuberías' },
  { name: 'Electricidad', key: 'electricity', icon: 'zap', helper: 'Instalaciones y reparaciones' },
  { name: 'Reparaciones', key: 'repairs', icon: 'toolbox', helper: 'Arreglos y montaje' },
  { name: 'Limpieza', key: 'cleaning', icon: 'spray', helper: 'Hogar, oficina y mudanza' },
  { name: 'Pintura', key: 'painting', icon: 'paintbrush', helper: 'Paredes y acabados' },
  { name: 'Jardinería', key: 'gardening', icon: 'leaf', helper: 'Jardines y mantenimiento' },
];

const COPY: Record<Locale, Record<string, string>> = {
  es: {
    home: 'Inicio', jobs: 'Mis trabajos', profile: 'Perfil', admin: 'Administración',
    customer: 'Cliente', provider: 'Profesional', adminMode: 'Admin', language: 'Idioma',
    hello: 'Resuelve lo de casa. A tu precio.', subtitle: 'Publica lo que necesitas, define cuánto quieres pagar y recibe profesionales listos para ayudarte.',
    post: 'Publicar un trabajo', popular: 'Servicios populares', popularSub: 'Encuentra ayuda para lo que necesitas hoy.', recent: 'Tu actividad', viewAll: 'Ver todo',
    title: '¿Qué necesitas resolver?', titleHint: 'Ej. Reparar un grifo de la cocina', description: 'Cuéntanos qué hay que hacer', descHint: 'Describe el problema y cualquier detalle útil...',
    price: 'Tu oferta', city: 'Ciudad o zona', payment: 'Forma de pago', cash: 'Efectivo', digital: 'Pago digital',
    cashHint: 'Pagas directamente al profesional al terminar.', digitalHint: 'Checkout digital de demostración; aún no procesa cobros.',
    publish: 'Publicar y buscar profesionales', back: 'Volver', chooseCategory: 'Elige una categoría',
    candidate: 'Revisa al profesional que aceptó tu precio', time: 'Tiempo para responder', accept: 'Confirmar profesional', reject: 'Rechazar y ver siguiente',
    verified: 'Identidad verificada', jobsDone: 'trabajos realizados', distance: 'Distancia', eta: 'Llegada estimada', agreed: 'Tu precio',
    waiting: 'Buscando profesionales en tu zona', queue: 'Si rechazas o no respondes, la oportunidad pasa al siguiente profesional de la cola.',
    confirmed: '¡Trabajo confirmado!', onTheWay: 'Marcar en camino', arrived: 'Confirmar llegada', start: 'Iniciar trabajo', finish: 'Marcar como terminado',
    confirmCompletion: 'Confirmar trabajo terminado', waitingCustomer: 'Esperando confirmación del cliente', completed: 'Trabajo completado',
    noJob: 'Todavía no tienes trabajos activos.', newJob: 'Crear otra solicitud', demo: 'Modo demostración',
    demoNote: 'Demostración interactiva. No se envían solicitudes reales ni se procesan pagos.', search: 'Busca un servicio o profesional',
    online: 'Disponible para trabajos', offline: 'No disponible', income: 'Ingresos del mes', active: 'Trabajos activos', rating: 'Calificación',
    providers: 'Profesionales', customers: 'Clientes', volume: 'Solicitudes', review: 'Reseñas',
    toastNext: 'La oportunidad pasó al siguiente profesional.', toastNoMore: 'No hay más candidatos. Seguimos buscando.',
    toastCreated: 'Solicitud publicada. Cambia al modo profesional para simular una aceptación.',
    providerTitle: 'Tu próximo trabajo empieza aquí', providerSub: 'Revisa solicitudes cercanas y acepta solo los trabajos que te convienen.',
    takeJob: 'Aceptar precio y pedir prioridad', waitingApproval: 'Tu solicitud está en espera. El cliente debe confirmar.',
    queuePosition: 'El cliente está revisando al profesional que tiene prioridad.',
    paymentTitle: 'Registrar el pago', reportCash: 'Informar que pagué en efectivo', cashPaid: 'Confirmar efectivo recibido',
    digitalPaid: 'Simular pago digital', waitingCashConfirmation: 'Esperando que el profesional confirme la recepción del efectivo.',
    customerApprove: 'Tú tienes la última palabra. El profesional solo recibe la reserva cuando confirmas.',
    customerView: 'Ver como cliente', providerView: 'Ver como profesional',
    switchProvider: 'Cambiar al modo profesional para aceptar esta solicitud',
    switchCustomer: 'Volver al cliente para revisar al profesional',
    priority: 'PRIORIDAD ACTUAL', noRequests: 'No hay solicitudes abiertas en esta zona.',
    cityName: 'Cusco, Perú', priceHint: 'El profesional decide si acepta tu oferta. No se negocia el precio en esta etapa.',
    details: 'Detalles del trabajo', summary: 'Resumen de la solicitud',
    created: 'Solicitud publicada', secure: 'Perfiles revisados', yourPrice: 'Tú propones el precio',
    steps: 'Así de fácil funciona', stepOne: 'Publica', stepOneSub: 'Describe el trabajo y fija tu precio.',
    stepTwo: 'Elige', stepTwoSub: 'Revisa quién acepta y confirma a una persona.', stepThree: 'Resuelve', stepThreeSub: 'Coordina, completa y califica el trabajo.',
    jobStatus: 'Estado de la solicitud', noProviders: 'Ampliaremos la búsqueda cuando se conecte la distribución real.',
    paymentMock: 'El pago digital es solo una demostración y no se realizará ningún cargo.',
    statusSearch: 'Buscando profesionales', statusPending: 'Esperando tu aprobación', statusConfirmed: 'Confirmado',
    profileDemo: 'Perfil de demostración', supportDemo: 'Soporte de demostración', category: 'Categoría',
    availableJobs: 'Solicitudes disponibles', viewMap: 'Ver mapa', area: 'Zona', today: 'Hoy · Lo antes posible',
    providerTips: 'Mejora tu perfil', providerTipsSub: 'Agrega certificaciones, zonas de servicio y fotos de tus trabajos para generar confianza.',
    performance: 'Resumen de actividad', recentOperations: 'Operaciones recientes', adminSub: 'Indicadores de ejemplo del marketplace.',
    support: '¿Necesitas ayuda?', supportSub: 'Estamos aquí para ayudarte.', contact: 'Contactar soporte', profileTitle: 'Tu perfil', profileDescription: 'Administra tus preferencias de WORKNOW.', demoAccount: 'Cuenta de demostración', accountRole: 'Tipo de cuenta', preferredLanguage: 'Idioma preferido', serviceCity: 'Ciudad de servicio', privacy: 'Privacidad y seguridad', privacySub: 'Tu dirección exacta solo se comparte cuando una reserva está confirmada.', contactSupport: 'Contactar con soporte',
  },
  en: {
    home: 'Home', jobs: 'My jobs', profile: 'Profile', admin: 'Administration', customer: 'Customer', provider: 'Provider', adminMode: 'Admin', language: 'Language',
    hello: 'Get it fixed. At your price.', subtitle: 'Post what you need, set your offer, and hear from professionals ready to help.', post: 'Post a job', popular: 'Popular services', popularSub: 'Find help for what you need today.', recent: 'Your activity', viewAll: 'View all',
    title: 'What do you need done?', titleHint: 'E.g. Fix a kitchen faucet', description: 'Tell us what needs to be done', descHint: 'Describe the issue and any useful details...', price: 'Your offer', city: 'City or area', payment: 'Payment method', cash: 'Cash', digital: 'Digital payment', cashHint: 'Pay the professional directly when finished.', digitalHint: 'Demo checkout; no payment is processed.', publish: 'Publish and find professionals', back: 'Back', chooseCategory: 'Choose a category',
    candidate: 'Review the professional who accepted your price', time: 'Time to respond', accept: 'Confirm professional', reject: 'Reject and see next', verified: 'Identity verified', jobsDone: 'jobs completed', distance: 'Distance', eta: 'Estimated arrival', agreed: 'Your offer', waiting: 'Finding professionals nearby', queue: 'If you reject or do not respond, the next professional in the queue gets a chance.', confirmed: 'Job confirmed!', onTheWay: 'Mark as on the way', arrived: 'Confirm arrival', start: 'Start job', finish: 'Mark as finished', confirmCompletion: 'Confirm completed work', waitingCustomer: 'Waiting for customer confirmation', completed: 'Job completed', noJob: 'You have no active jobs yet.', newJob: 'Create another request', demo: 'Demo mode', demoNote: 'Interactive demo. No real requests are sent and no payments are processed.', search: 'Search a service or professional', online: 'Available for jobs', offline: 'Unavailable', income: 'Monthly earnings', active: 'Active jobs', rating: 'Rating', providers: 'Professionals', customers: 'Customers', volume: 'Requests', review: 'Reviews', toastNext: 'Priority moved to the next professional.', toastNoMore: 'No more candidates. Still searching.', toastCreated: 'Request posted. Switch to Provider mode to simulate acceptance.', providerTitle: 'Your next job starts here', providerSub: 'Review nearby requests and accept the jobs that work for you.', takeJob: 'Accept offer and request priority', waitingApproval: 'Your request is waiting for customer confirmation.', queuePosition: 'The customer is reviewing the priority professional.', paymentTitle: 'Record payment', reportCash: 'Report cash payment', cashPaid: 'Confirm cash received', digitalPaid: 'Simulate digital payment', waitingCashConfirmation: 'Waiting for provider to confirm cash receipt.', customerApprove: 'You have the final say. A booking is created only after you confirm.', customerView: 'View as customer', providerView: 'View as provider', switchProvider: 'Switch to Provider mode to accept this request', switchCustomer: 'Return to Customer mode to review the professional', priority: 'CURRENT PRIORITY', noRequests: 'No open requests in this area.', cityName: 'Cusco, Peru', priceHint: 'The professional decides whether to accept your offer. No negotiation at this stage.', details: 'Job details', summary: 'Request summary', created: 'Request posted', secure: 'Reviewed profiles', yourPrice: 'You set the price', steps: 'How it works', stepOne: 'Post', stepOneSub: 'Describe the job and set your offer.', stepTwo: 'Choose', stepTwoSub: 'Review interested professionals and confirm one.', stepThree: 'Done', stepThreeSub: 'Coordinate, complete and rate the work.', jobStatus: 'Request status', noProviders: 'Search expansion will be enabled with live matching.', paymentMock: 'Digital payment is a demo only. No charge will be made.', statusSearch: 'Finding professionals', statusPending: 'Waiting for your approval', statusConfirmed: 'Confirmed', profileDemo: 'Demo profile', supportDemo: 'Demo support', category: 'Category', availableJobs: 'Available requests', viewMap: 'View map', area: 'Area', today: 'Today · ASAP', providerTips: 'Improve your profile', providerTipsSub: 'Add certificates, service areas and photos to build trust.', performance: 'Activity overview', recentOperations: 'Recent operations', adminSub: 'Sample marketplace indicators.', support: 'Need help?', supportSub: 'We are here to help.', contact: 'Contact support', profileTitle: 'Your profile', profileDescription: 'Manage your WORKNOW preferences.', demoAccount: 'Demo account', accountRole: 'Account type', preferredLanguage: 'Preferred language', serviceCity: 'Service city', privacy: 'Privacy and security', privacySub: 'Your exact address is shared only after a booking is confirmed.', contactSupport: 'Contact support',
  },
  he: {
    home: 'בית', jobs: 'העבודות שלי', profile: 'פרופיל', admin: 'ניהול', customer: 'לקוח', provider: 'בעל מקצוע', adminMode: 'מנהל', language: 'שפה',
    hello: 'מתקנים את הבית. במחיר שלך.', subtitle: 'מפרסמים מה צריך, קובעים הצעת מחיר ומקבלים פניות מבעלי מקצוע.', post: 'פרסום עבודה', popular: 'שירותים פופולריים', popularSub: 'עזרה לכל מה שצריך בבית ובעסק.', recent: 'הפעילות שלך', viewAll: 'הצג הכול',
    title: 'מה צריך לבצע?', titleHint: 'לדוגמה: תיקון ברז במטבח', description: 'תיאור העבודה', descHint: 'תאר מה קרה ומה צריך לעשות...', price: 'הצעת המחיר שלך', city: 'עיר או אזור', payment: 'אמצעי תשלום', cash: 'מזומן', digital: 'תשלום דיגיטלי', cashHint: 'משלמים ישירות לבעל המקצוע בסיום.', digitalHint: 'הדגמת תשלום בלבד; לא מתבצע חיוב.', publish: 'פרסם וחפש בעלי מקצוע', back: 'חזרה', chooseCategory: 'בחר קטגוריה',
    candidate: 'בדוק את בעל המקצוע שהסכים למחיר שלך', time: 'זמן לאישור', accept: 'אשר בעל מקצוע', reject: 'דחה ועבור לבא בתור', verified: 'זהות מאומתת', jobsDone: 'עבודות הושלמו', distance: 'מרחק', eta: 'זמן הגעה משוער', agreed: 'ההצעה שלך', waiting: 'מחפשים בעלי מקצוע באזור', queue: 'בדחייה או בחוסר תגובה, ההזדמנות תעבור לבעל המקצוע הבא.', confirmed: 'העבודה אושרה!', onTheWay: 'סמן כדרך', arrived: 'אשר הגעה', start: 'התחל עבודה', finish: 'סמן כסיום', confirmCompletion: 'אישור סיום העבודה', waitingCustomer: 'ממתינים לאישור הלקוח', completed: 'העבודה הושלמה', noJob: 'אין עדיין עבודות פעילות.', newJob: 'יצירת בקשה נוספת', demo: 'מצב הדגמה', demoNote: 'הדגמה אינטראקטיבית. לא נשלחות בקשות ולא מתבצעים תשלומים אמיתיים.', search: 'חיפוש שירות או בעל מקצוע', online: 'זמין לעבודות', offline: 'לא זמין', income: 'הכנסות החודש', active: 'עבודות פעילות', rating: 'דירוג', providers: 'בעלי מקצוע', customers: 'לקוחות', volume: 'בקשות', review: 'ביקורות', toastNext: 'ההזדמנות עברה לבעל המקצוע הבא.', toastNoMore: 'אין מועמדים נוספים. החיפוש נמשך.', toastCreated: 'הבקשה פורסמה. עבור למצב בעל מקצוע כדי לדמות קבלה.', providerTitle: 'העבודה הבאה שלך מתחילה כאן', providerSub: 'בדוק בקשות קרובות וקבל עבודות שמתאימות לך.', takeJob: 'קבל את המחיר ובקש קדימות', waitingApproval: 'הבקשה שלך ממתינה לאישור הלקוח.', queuePosition: 'הלקוח בודק את בעל המקצוע שקיבל קדימות.', paymentTitle: 'רישום תשלום', reportCash: 'דווח ששילמתי במזומן', cashPaid: 'אשר קבלת מזומן', digitalPaid: 'הדמיית תשלום דיגיטלי', waitingCashConfirmation: 'ממתינים לאישור בעל המקצוע שקיבל את המזומן.', customerApprove: 'המילה האחרונה אצלך. הזמנה נוצרת רק לאחר האישור שלך.', customerView: 'הצג כלקוח', providerView: 'הצג כבעל מקצוע', switchProvider: 'עבור למצב בעל מקצוע כדי לקבל את הבקשה', switchCustomer: 'חזור ללקוח כדי לבדוק את בעל המקצוע', priority: 'קדימות נוכחית', noRequests: 'אין בקשות פתוחות באזור הזה.', cityName: 'קוסקו, פרו', priceHint: 'בעל המקצוע מחליט אם לקבל את ההצעה. בשלב זה אין משא ומתן.', details: 'פרטי העבודה', summary: 'סיכום הבקשה', created: 'הבקשה פורסמה', secure: 'פרופילים נבדקו', yourPrice: 'אתה קובע את המחיר', steps: 'כך זה עובד', stepOne: 'מפרסמים', stepOneSub: 'מתארים את העבודה וקובעים מחיר.', stepTwo: 'בוחרים', stepTwoSub: 'בודקים מי מעוניין ומאשרים אדם אחד.', stepThree: 'מסיימים', stepThreeSub: 'מתאמים, משלימים ומדרגים.', jobStatus: 'מצב הבקשה', noProviders: 'הרחבת החיפוש תופעל לאחר חיבור מנוע התאמה חי.', paymentMock: 'תשלום דיגיטלי הוא הדגמה בלבד. לא יתבצע חיוב.', statusSearch: 'מחפשים בעלי מקצוע', statusPending: 'ממתינים לאישור שלך', statusConfirmed: 'אושר', profileDemo: 'פרופיל הדגמה', supportDemo: 'תמיכת הדגמה', category: 'קטגוריה', availableJobs: 'בקשות זמינות', viewMap: 'הצג מפה', area: 'אזור', today: 'היום · בהקדם', providerTips: 'שפר את הפרופיל', providerTipsSub: 'הוסף תעודות, אזורי שירות ותמונות כדי לבנות אמון.', performance: 'סקירת פעילות', recentOperations: 'פעולות אחרונות', adminSub: 'נתוני הדגמה של המרקטפלייס.', support: 'צריך עזרה?', supportSub: 'אנחנו כאן כדי לעזור.', contact: 'פנה לתמיכה', profileTitle: 'הפרופיל שלך', profileDescription: 'ניהול ההעדפות שלך ב־WORKNOW.', demoAccount: 'חשבון הדגמה', accountRole: 'סוג חשבון', preferredLanguage: 'שפה מועדפת', serviceCity: 'עיר שירות', privacy: 'פרטיות ואבטחה', privacySub: 'הכתובת המדויקת נחשפת רק לאחר אישור הזמנה.', contactSupport: 'פנייה לתמיכה',
  },
};

function money(value: number) {
  return `S/ ${value.toFixed(2)}`;
}
function timeLabel(seconds: number) {
  return `${Math.floor(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}`;
}

function Pill({ children, tone = 'neutral' }: { children: React.ReactNode; tone?: 'neutral' | 'green' | 'blue' | 'amber' | 'red' }) {
  const toneStyle = tone === 'green' ? styles.pillGreen : tone === 'blue' ? styles.pillBlue : tone === 'amber' ? styles.pillAmber : tone === 'red' ? styles.pillRed : styles.pillNeutral;
  return <View style={[styles.pill, toneStyle]}><Text style={[styles.pillText, tone === 'green' ? styles.pillTextGreen : tone === 'blue' ? styles.pillTextBlue : tone === 'amber' ? styles.pillTextAmber : tone === 'red' ? styles.pillTextRed : styles.pillTextNeutral]}>{children}</Text></View>;
}

function Button({ label, onPress, variant = 'primary', disabled = false, icon }: { label: string; onPress: () => void; variant?: 'primary' | 'secondary' | 'danger' | 'quiet'; disabled?: boolean; icon?: IconName }) {
  const [focused, setFocused] = useState(false);
  const variantStyle = variant === 'primary' ? styles.buttonPrimary : variant === 'secondary' ? styles.buttonSecondary : variant === 'danger' ? styles.buttonDanger : styles.buttonQuiet;
  const labelStyle = variant === 'primary' ? styles.buttonTextPrimary : variant === 'danger' ? styles.buttonTextDanger : styles.buttonTextSecondary;
  const iconColor = variant === 'primary' ? '#FFFFFF' : variant === 'danger' ? C.danger : C.inkMuted;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled }}
      disabled={disabled}
      onPress={onPress}
      onFocus={() => setFocused(true)}
      onBlur={() => setFocused(false)}
      style={({ pressed }) => [styles.button, variantStyle, disabled && styles.buttonDisabled, focused && styles.focusRing, pressed && !disabled && styles.buttonPressed]}
    >
      {icon ? <Icon name={icon} size={17} color={iconColor} /> : null}
      <Text style={[styles.buttonText, labelStyle]}>{label}</Text>
    </Pressable>
  );
}

function SectionHeading({ title, subtitle, action, onAction }: { title: string; subtitle?: string; action?: string; onAction?: () => void }) {
  return (
    <View style={styles.sectionHeading}>
      <View style={styles.sectionHeadingCopy}>
        <Text style={styles.sectionTitle}>{title}</Text>
        {subtitle ? <Text style={styles.sectionSubtitle}>{subtitle}</Text> : null}
      </View>
      {action && onAction ? <Pressable accessibilityRole="button" onPress={onAction} style={styles.textAction}><Text style={styles.textActionText}>{action}</Text><Icon name="arrow-right" size={15} color={C.primary} /></Pressable> : null}
    </View>
  );
}

function CategoryCard({ item, count, onPress }: { item: (typeof CATEGORIES)[number]; count: string; onPress: () => void }) {
  const [focused, setFocused] = useState(false);
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={item.name} onFocus={() => setFocused(true)} onBlur={() => setFocused(false)} onPress={onPress} style={({ pressed }) => [styles.categoryCard, focused && styles.focusRing, pressed && styles.cardPressed]}>
      <View style={styles.categoryIconBox}><Icon name={item.icon} size={22} color={C.primary} /></View>
      <Text style={styles.categoryName}>{item.name}</Text>
      <Text style={styles.categoryHelper}>{item.helper}</Text>
      <View style={styles.categoryFooter}><Text style={styles.categoryCount}>{count}</Text><Icon name="chevron-right" size={15} color={C.inkSubtle} /></View>
    </Pressable>
  );
}

function ProviderAvatar({ provider, size = 58 }: { provider: Provider; size?: number }) {
  return <View style={[styles.avatar, { width: size, height: size, borderRadius: size * 0.31, backgroundColor: provider.tint }]}><Text style={[styles.avatarText, { fontSize: size * 0.28 }]}>{provider.initials}</Text></View>;
}

function MetricCard({ icon, value, label, tone = 'green' }: { icon: IconName; value: string; label: string; tone?: 'green' | 'blue' | 'amber' }) {
  const color = tone === 'green' ? C.primary : tone === 'blue' ? C.info : C.accent;
  const bg = tone === 'green' ? C.primarySoft : tone === 'blue' ? C.infoSoft : C.accentSoft;
  return <View style={styles.metricCard}><View style={[styles.metricIcon, { backgroundColor: bg }]}><Icon name={icon} color={color} size={18} /></View><Text style={styles.metricValue}>{value}</Text><Text style={styles.metricLabel}>{label}</Text></View>;
}

export default function App() {
  const [fontsLoaded, fontsError] = useFonts({ WixMadeforDisplay_400Regular, WixMadeforDisplay_500Medium, WixMadeforDisplay_600SemiBold, WixMadeforDisplay_700Bold, WixMadeforDisplay_800ExtraBold, InstrumentSans_400Regular, InstrumentSans_500Medium, InstrumentSans_600SemiBold, InstrumentSans_700Bold });
  setFontsReady(fontsLoaded);
  const { width } = useWindowDimensions();
  const colorScheme = useColorScheme();
  const [themeMode, setThemeMode] = useState<ThemeMode>('system');
  const resolvedTheme = themeMode === 'system' ? (colorScheme === 'dark' ? 'dark' : 'light') : themeMode;
  setActiveTheme(themeMode, colorScheme);
  const isDesktop = width >= 1024;
  const isTablet = width >= 700 && width < 1024;
  const isMobile = width < 700;
  const authEnabled = process.env.EXPO_PUBLIC_ENABLE_AUTH === 'true' && isSupabaseConfigured;
  const [authReady, setAuthReady] = useState(!authEnabled);
  const [session, setSession] = useState<Session | null>(null);
  const [mode, setMode] = useState<Mode>('customer');
  const [locale, setLocale] = useState<Locale>('es');
  const [page, setPage] = useState<Page>('home');
  const [job, setJob] = useState<Job | null>(null);
  const [candidateIndex, setCandidateIndex] = useState(0);
  const [seconds, setSeconds] = useState(120);
  const [title, setTitle] = useState('Reparar un grifo de la cocina');
  const [description, setDescription] = useState('El grifo pierde agua y parece que hay que cambiar una junta.');
  const [category, setCategory] = useState('Plomería');
  const [price, setPrice] = useState('80');
  const [city, setCity] = useState('Cusco');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('cash');
  const [providerAvailable, setProviderAvailable] = useState(true);
  const [searchText, setSearchText] = useState('');
  const [toast, setToast] = useState('');
  const [proId, setProId] = useState<string>(PROVIDERS[0].id);
  const [fieldError, setFieldError] = useState('');
  const [paymentRecorded, setPaymentRecorded] = useState(false);
  const [cashReported, setCashReported] = useState(false);

  useEffect(() => {
    AsyncStorage.getItem('worknow-theme-mode').then((saved) => {
      if (saved === 'system' || saved === 'light' || saved === 'dark') setThemeMode(saved);
    }).catch(() => undefined);
  }, []);

  const changeThemeMode = (next: ThemeMode) => {
    setThemeMode(next);
    void AsyncStorage.setItem('worknow-theme-mode', next).catch(() => undefined);
  };

  const t = (key: string) => COPY[locale][key] ?? COPY.es[key] ?? key;
  const isRtl = locale === 'he';
  const rtl = isRtl ? styles.rtl : undefined;
  const currentProvider = job?.activeProvider ?? null;

  useEffect(() => {
    if (!authEnabled || !supabase) {
      setAuthReady(true);
      return;
    }
    let mounted = true;
    const client = supabase;
    client.auth.getSession().then(({ data }) => {
      if (mounted) {
        setSession(data.session);
        setAuthReady(true);
      }
    }).catch(() => {
      if (mounted) setAuthReady(true);
    });
    const { data: { subscription } } = client.auth.onAuthStateChange((_event, nextSession) => {
      setSession(nextSession);
      setAuthReady(true);
    });
    return () => {
      mounted = false;
      subscription.unsubscribe();
    };
  }, [authEnabled]);

  useEffect(() => {
    if (job?.status !== 'candidate_pending') return;
    const interval = setInterval(() => setSeconds((current) => Math.max(0, current - 1)), 1000);
    return () => clearInterval(interval);
  }, [job?.status, candidateIndex]);

  useEffect(() => {
    if (!job || job.status !== 'candidate_pending' || seconds !== 0) return;
    const nextIndex = candidateIndex + 1;
    if (nextIndex < PROVIDERS.length) {
      setCandidateIndex(nextIndex);
      setJob((current) => current ? { ...current, activeProvider: PROVIDERS[nextIndex] } : current);
      setSeconds(120);
      setToast(t('toastNext'));
    } else {
      setJob((current) => current ? { ...current, status: 'searching', activeProvider: null } : current);
      setToast(t('toastNoMore'));
    }
  }, [seconds, job?.status, candidateIndex, locale]);

  useEffect(() => {
    if (!toast) return;
    const timeout = setTimeout(() => setToast(''), 3600);
    return () => clearTimeout(timeout);
  }, [toast]);

  const stats = useMemo(() => ({ providers: 42, customers: 318, requests: 126, completed: 98 }), []);
  const visibleCategories = CATEGORIES.filter((item) => `${item.name} ${item.helper}`.toLowerCase().includes(searchText.toLowerCase()));

  if (!fontsLoaded && !fontsError) return <View style={{ flex: 1, backgroundColor: tokens.color.canvas }} />;
  if (authEnabled && !authReady) {
    return <SafeAreaView style={styles.safeArea}><View style={styles.authLoading}><ActivityIndicator color={C.primary} size="large" /><Text style={styles.pageSubtitle}>Comprobando la sesión…</Text></View></SafeAreaView>;
  }
  if (authEnabled && !session) return <AuthScreen locale={locale} onLocaleChange={setLocale} />;
  if (authEnabled && session) {
    return (
      <LiveMarketplace
        session={session}
        locale={locale}
        onLocaleChange={setLocale}
        themeMode={themeMode}
        onThemeModeChange={changeThemeMode}
        onSignOut={() => {
          void signOut().catch((error) => {
            const message = error instanceof Error ? error.message : 'No se pudo cerrar la sesión.';
            Alert.alert('WORKNOW', message);
          });
        }}
      />
    );
  }

  const startNewJob = () => {
    if (job?.status === 'completed' && paymentRecorded) setJob(null);
    setPage('create');
    setFieldError('');
  };

  const createJob = () => {
    const parsed = Number(price.replace(',', '.'));
    if (!title.trim() || !description.trim() || !Number.isFinite(parsed) || parsed <= 0 || parsed > 100000) {
      setFieldError('Completa el título, la descripción y una oferta válida en soles.');
      setToast('Revisa los campos marcados antes de publicar.');
      return;
    }
    setFieldError('');
    setCandidateIndex(0);
    setSeconds(120);
    setPaymentRecorded(false);
    setCashReported(false);
    setJob({
      id: `WN-${Math.floor(10000 + Math.random() * 89999)}`,
      title: title.trim(),
      description: description.trim(),
      category,
      price: parsed,
      city: city.trim() || 'Cusco',
      paymentMethod,
      status: 'searching',
      activeProvider: null,
      createdAt: new Date().toLocaleTimeString(locale === 'he' ? 'he-IL' : locale === 'en' ? 'en-US' : 'es-PE', { hour: '2-digit', minute: '2-digit' }),
    });
    setMode('customer');
    setPage('job');
    setToast(t('toastCreated'));
  };

  const takePriority = () => {
    if (!job || job.status !== 'searching' || !providerAvailable) return;
    setCandidateIndex(0);
    setSeconds(120);
    setJob({ ...job, status: 'candidate_pending', activeProvider: PROVIDERS[0] });
    setToast('Aceptaste la oferta. Ahora el cliente debe confirmar.');
  };

  const rejectCandidate = () => {
    if (!job || job.status !== 'candidate_pending') return;
    const nextIndex = candidateIndex + 1;
    if (nextIndex < PROVIDERS.length) {
      setCandidateIndex(nextIndex);
      setSeconds(120);
      setJob({ ...job, activeProvider: PROVIDERS[nextIndex] });
      setToast(t('toastNext'));
    } else {
      setJob({ ...job, status: 'searching', activeProvider: null });
      setToast(t('toastNoMore'));
    }
  };

  const approveCandidate = () => {
    if (!job || !currentProvider || job.status !== 'candidate_pending') return;
    setJob({ ...job, status: 'confirmed' });
    setToast(t('confirmed'));
  };

  const advanceJob = () => {
    if (!job) return;
    const nextStatus: Partial<Record<JobStatus, JobStatus>> = {
      confirmed: 'en_route', en_route: 'arrived', arrived: 'in_progress', in_progress: 'awaiting_customer_approval',
    };
    const next = nextStatus[job.status];
    if (next) setJob({ ...job, status: next });
  };

  const confirmCompletion = () => {
    if (!job || job.status !== 'awaiting_customer_approval') return;
    setJob({ ...job, status: 'completed' });
    setToast(t('completed'));
  };

  const recordPayment = () => {
    if (!job || job.status !== 'completed') return;
    if (job.paymentMethod === 'cash' && mode === 'customer' && !cashReported) {
      setCashReported(true);
      setToast(t('waitingCashConfirmation'));
      return;
    }
    if (job.paymentMethod === 'cash' && mode === 'provider' && cashReported) {
      setPaymentRecorded(true);
      setToast('Pago en efectivo registrado en la demostración.');
      return;
    }
    if (job.paymentMethod === 'digital' && mode === 'customer') {
      setPaymentRecorded(true);
      setToast('Pago digital simulado. No se realizó ningún cargo.');
    }
  };

  const setRole = (nextMode: Mode) => {
    setMode(nextMode);
    setPage(nextMode === 'customer' && job ? 'job' : 'home');
  };

  const renderCreate = () => (
    <View style={styles.panel}>
      <View style={styles.pageHeader}>
        <View style={styles.pageHeaderCopy}>
          <Text style={styles.eyebrow}>{t('post').toUpperCase()}</Text>
          <Text style={[styles.pageTitle, rtl]}>{t('title')}</Text>
          <Text style={[styles.pageSubtitle, rtl]}>Un poco de contexto ayuda a recibir ofertas de profesionales adecuados.</Text>
        </View>
        <Button label={t('back')} icon="arrow-right" variant="secondary" onPress={() => setPage('home')} />
      </View>
      <View style={[styles.formLayout, isTablet && styles.formLayoutTablet]}>
        <View style={styles.formMain}>
          <Text style={[styles.fieldLabel, rtl]}>{t('title')}</Text>
          <TextInput accessibilityLabel={t('title')} value={title} onChangeText={(value) => { setTitle(value); setFieldError(''); }} placeholder={t('titleHint')} placeholderTextColor={C.inkSubtle} style={[styles.input, rtl]} maxLength={100} />
          <Text style={[styles.fieldLabel, rtl]}>{t('category')}</Text>
          <View style={styles.categorySelectGrid}>
            {CATEGORIES.map((item) => (
              <Pressable key={item.key} accessibilityRole="button" accessibilityState={{ selected: category === item.name }} onPress={() => setCategory(item.name)} style={[styles.categorySelect, category === item.name && styles.categorySelectActive]}>
                <View style={[styles.categorySelectIcon, category === item.name && styles.categorySelectIconActive]}><Icon name={item.icon} size={18} color={category === item.name ? '#FFFFFF' : C.primary} /></View>
                <Text style={[styles.categorySelectText, category === item.name && styles.categorySelectTextActive]}>{item.name}</Text>
                {category === item.name ? <Icon name="circle-check" size={16} color={C.primary} /> : null}
              </Pressable>
            ))}
          </View>
          <Text style={[styles.fieldLabel, rtl]}>{t('description')}</Text>
          <TextInput accessibilityLabel={t('description')} value={description} onChangeText={(value) => { setDescription(value); setFieldError(''); }} placeholder={t('descHint')} placeholderTextColor={C.inkSubtle} multiline numberOfLines={5} textAlignVertical="top" style={[styles.input, styles.textArea, rtl]} maxLength={1200} />
          <Text style={[styles.fieldLabel, rtl]}>{t('city')}</Text>
          <View style={styles.inputWithIcon}><Icon name="map-pin" size={18} color={C.inkSubtle} /><TextInput accessibilityLabel={t('city')} value={city} onChangeText={setCity} placeholder="Cusco" placeholderTextColor={C.inkSubtle} style={[styles.inputText, rtl]} /></View>
          {fieldError ? <View style={styles.errorBox}><Icon name="info" color={C.danger} size={17} /><Text style={styles.errorText}>{fieldError}</Text></View> : null}
        </View>
        <View style={styles.formAside}>
          <View style={styles.offerCard}>
            <Text style={styles.offerEyebrow}>{t('price').toUpperCase()}</Text>
            <Text style={styles.offerHeading}>¿Cuánto quieres pagar?</Text>
            <View style={styles.offerInputRow}><Text style={styles.offerCurrency}>S/</Text><TextInput accessibilityLabel={t('price')} value={price} onChangeText={(value) => { setPrice(value); setFieldError(''); }} keyboardType="decimal-pad" style={styles.offerInput} /></View>
            <Text style={styles.offerHint}>{t('priceHint')}</Text>
          </View>
          <Text style={styles.fieldLabel}>{t('payment')}</Text>
          <Pressable accessibilityRole="radio" accessibilityState={{ checked: paymentMethod === 'cash' }} onPress={() => setPaymentMethod('cash')} style={[styles.paymentOption, paymentMethod === 'cash' && styles.paymentOptionActive]}>
            <View style={[styles.paymentIconBox, paymentMethod === 'cash' && styles.paymentIconBoxActive]}><Icon name="wallet" size={19} color={paymentMethod === 'cash' ? C.primary : C.inkMuted} /></View>
            <View style={styles.paymentCopy}><Text style={styles.paymentTitle}>{t('cash')}</Text><Text style={styles.paymentHint}>{t('cashHint')}</Text></View>
            <View style={[styles.radioOuter, paymentMethod === 'cash' && styles.radioOuterActive]}>{paymentMethod === 'cash' ? <View style={styles.radioInner} /> : null}</View>
          </Pressable>
          <Pressable accessibilityRole="radio" accessibilityState={{ checked: paymentMethod === 'digital' }} onPress={() => setPaymentMethod('digital')} style={[styles.paymentOption, paymentMethod === 'digital' && styles.paymentOptionActive]}>
            <View style={[styles.paymentIconBox, paymentMethod === 'digital' && styles.paymentIconBoxActive]}><Icon name="credit-card" size={19} color={paymentMethod === 'digital' ? C.primary : C.inkMuted} /></View>
            <View style={styles.paymentCopy}><Text style={styles.paymentTitle}>{t('digital')}</Text><Text style={styles.paymentHint}>{t('digitalHint')}</Text></View>
            <View style={[styles.radioOuter, paymentMethod === 'digital' && styles.radioOuterActive]}>{paymentMethod === 'digital' ? <View style={styles.radioInner} /> : null}</View>
          </Pressable>
          {paymentMethod === 'digital' ? <View style={styles.demoInfo}><Icon name="info" size={16} color={C.info} /><Text style={styles.demoInfoText}>{t('paymentMock')}</Text></View> : null}
          <View style={styles.reassuranceBox}><Icon name="shield-check" size={18} color={C.primary} /><Text style={styles.reassuranceText}>{t('customerApprove')}</Text></View>
          <Button label={t('publish')} icon="arrow-right" onPress={createJob} />
          <View style={styles.secureNote}><Icon name="lock" size={12} color={C.inkSubtle} /><Text style={styles.secureNoteText}>Tu dirección exacta solo se comparte tras confirmar la reserva.</Text></View>
        </View>
      </View>
    </View>
  );

  const renderSearchState = () => (
    <View style={styles.waitingPanel}>
      <View style={styles.waitingIcon}><ActivityIndicator color={C.primary} size="large" /></View>
      <Pill tone="blue">{t('statusSearch')}</Pill>
      <Text style={styles.waitingTitle}>{t('waiting')}</Text>
      <Text style={styles.waitingSubtitle}>{t('noProviders')}</Text>
      {job ? <View style={styles.waitingSummary}><Text style={styles.summaryLabel}>{t('summary')}</Text><Text style={styles.summaryJob}>{job.title}</Text><Text style={styles.summaryMeta}>{job.category} · {job.city}</Text><Text style={styles.summaryAmount}>{money(job.price)}</Text></View> : null}
      <Button label={t('switchProvider')} icon="briefcase" variant="secondary" onPress={() => setRole('provider')} />
      <Button label={t('newJob')} variant="quiet" onPress={startNewJob} />
    </View>
  );

  const renderCandidate = () => {
    if (!job) return null;
    if (job.status === 'searching') return renderSearchState();
    if (job.status !== 'candidate_pending' || !currentProvider) return null;
    const progressWidth = `${Math.max(0, (seconds / 120) * 100)}%` as `${number}%`;
    return (
      <View style={styles.panel}>
        <View style={styles.candidateHeader}>
          <View style={styles.candidateCopy}>
            <Pill tone="amber">{t('priority')}</Pill>
            <Text style={[styles.pageTitle, rtl]}>{t('candidate')}</Text>
            <Text style={[styles.pageSubtitle, rtl]}>La persona acepta tu oferta primero; tú decides si quieres trabajar con ella.</Text>
          </View>
          <View style={styles.timerPanel}>
            <View style={styles.timerHead}><Icon name="timer" size={16} color={C.warning} /><Text style={styles.timerCaption}>{t('time')}</Text></View>
            <Text style={styles.timerValue}>{timeLabel(seconds)}</Text>
            <View style={styles.timerTrack}><View style={[styles.timerFill, { width: progressWidth }]} /></View>
          </View>
        </View>
        <View style={styles.candidateCard}>
          <View style={styles.providerIdentity}>
            <ProviderAvatar provider={currentProvider} size={70} />
            <View style={styles.providerIdentityCopy}>
              <View style={styles.nameAndVerify}><Text style={styles.providerName}>{currentProvider.name}</Text><Pill tone="green">{t('verified')}</Pill></View>
              <Text style={styles.providerTrade}>{currentProvider.trade}</Text>
              <View style={styles.ratingMeta}><Icon name="star" size={14} color={C.accent} /><Text style={styles.ratingText}>{currentProvider.rating.toFixed(1)}</Text><Text style={styles.dotSeparator}>·</Text><Text style={styles.providerMetaText}>{currentProvider.jobs} {t('jobsDone')}</Text></View>
            </View>
          </View>
          <View style={styles.candidateDivider} />
          <View style={styles.providerFacts}>
            <View style={styles.providerFact}><Icon name="map-pin" size={16} color={C.inkSubtle} /><Text style={styles.providerFactLabel}>{t('distance')}</Text><Text style={styles.providerFactValue}>{currentProvider.distance}</Text></View>
            <View style={styles.providerFact}><Icon name="clock" size={16} color={C.inkSubtle} /><Text style={styles.providerFactLabel}>{t('eta')}</Text><Text style={styles.providerFactValue}>{currentProvider.eta}</Text></View>
            <View style={styles.providerFact}><Icon name="wallet" size={16} color={C.inkSubtle} /><Text style={styles.providerFactLabel}>{t('agreed')}</Text><Text style={styles.providerFactValue}>{money(job.price)}</Text></View>
          </View>
        </View>
        <View style={styles.queueExplanation}><Icon name="list" size={17} color={C.info} /><Text style={styles.queueExplanationText}>{t('queue')}</Text></View>
        {mode === 'customer' ? (
          <View style={styles.actionRow}>
            <View style={styles.actionFlex}><Button label={t('reject')} variant="secondary" onPress={rejectCandidate} /></View>
            <View style={styles.actionFlex}><Button label={t('accept')} icon="check" onPress={approveCandidate} /></View>
          </View>
        ) : (
          <View style={styles.roleNotice}><Icon name="clock" color={C.warning} size={18} /><Text style={styles.roleNoticeText}>{t('waitingApproval')}</Text><Button label={t('switchCustomer')} variant="secondary" onPress={() => setRole('customer')} /></View>
        )}
      </View>
    );
  };

  const renderConfirmedJob = () => {
    if (!job || ['searching', 'candidate_pending'].includes(job.status)) return null;
    const steps: { key: JobStatus; label: string; icon: IconName }[] = [
      { key: 'confirmed', label: 'Confirmado', icon: 'check' },
      { key: 'en_route', label: 'En camino', icon: 'route' },
      { key: 'arrived', label: 'Llegó', icon: 'map-pin' },
      { key: 'in_progress', label: 'En trabajo', icon: 'wrench' },
      { key: 'awaiting_customer_approval', label: 'Revisión', icon: 'clipboard' },
      { key: 'completed', label: 'Finalizado', icon: 'circle-check' },
    ];
    const order: JobStatus[] = ['confirmed', 'en_route', 'arrived', 'in_progress', 'awaiting_customer_approval', 'completed'];
    const activeIndex = order.indexOf(job.status);
    const providerAction: Partial<Record<JobStatus, string>> = { confirmed: t('onTheWay'), en_route: t('arrived'), arrived: t('start'), in_progress: t('finish') };
    return (
      <View style={styles.panel}>
        <View style={styles.confirmedHeader}>
          <View style={styles.confirmedCopy}><Pill tone="green">{job.id}</Pill><Text style={[styles.pageTitle, rtl]}>{job.status === 'completed' ? t('completed') : t('confirmed')}</Text><Text style={styles.pageSubtitle}>{job.title}</Text></View>
          <View style={styles.confirmedMark}><Icon name="check" size={26} color={C.primary} /></View>
        </View>
        {currentProvider ? <View style={styles.confirmProviderCard}><ProviderAvatar provider={currentProvider} size={52} /><View style={styles.confirmProviderCopy}><Text style={styles.providerName}>{currentProvider.name}</Text><Text style={styles.providerTrade}>{currentProvider.trade}</Text></View><Text style={styles.confirmPrice}>{money(job.price)}</Text></View> : null}
        <View style={styles.timeline}>
          {steps.map((step, index) => {
            const active = index <= activeIndex;
            return <View key={step.key} style={styles.timelineStep}><View style={[styles.timelineIcon, active && styles.timelineIconActive]}><Icon name={step.icon} color={active ? '#FFFFFF' : C.inkSubtle} size={15} /></View><Text style={[styles.timelineLabel, active && styles.timelineLabelActive]}>{step.label}</Text>{index < steps.length - 1 ? <View style={[styles.timelineConnector, index < activeIndex && styles.timelineConnectorActive]} /> : null}</View>;
          })}
        </View>
        <View style={styles.jobInfoGrid}>
          <View style={styles.jobInfoItem}><Text style={styles.jobInfoLabel}>{t('category')}</Text><Text style={styles.jobInfoValue}>{job.category}</Text></View>
          <View style={styles.jobInfoItem}><Text style={styles.jobInfoLabel}>{t('area')}</Text><Text style={styles.jobInfoValue}>{job.city}</Text></View>
          <View style={styles.jobInfoItem}><Text style={styles.jobInfoLabel}>{t('payment')}</Text><Text style={styles.jobInfoValue}>{job.paymentMethod === 'cash' ? t('cash') : t('digital')}</Text></View>
        </View>
        {mode === 'provider' && providerAction[job.status] ? <Button label={providerAction[job.status] as string} icon="arrow-right" onPress={advanceJob} /> : null}
        {job.status === 'awaiting_customer_approval' && mode === 'customer' ? <View style={styles.confirmationBox}><Icon name="file-check" size={20} color={C.primary} /><Text style={styles.confirmationText}>Revisa el resultado antes de confirmar que el trabajo está terminado.</Text><Button label={t('confirmCompletion')} icon="check" onPress={confirmCompletion} /></View> : null}
        {job.status === 'awaiting_customer_approval' && mode === 'provider' ? <View style={styles.roleNotice}><Icon name="clock" color={C.warning} size={18} /><Text style={styles.roleNoticeText}>{t('waitingCustomer')}</Text></View> : null}
        {job.status === 'completed' && !paymentRecorded ? (
          <View style={styles.paymentPanel}>
            <Text style={styles.paymentPanelTitle}>{t('paymentTitle')}</Text>
            <View style={styles.paymentSummary}><Text style={styles.paymentSummaryLabel}>Total acordado</Text><Text style={styles.paymentSummaryValue}>{money(job.price)}</Text></View>
            {job.paymentMethod === 'cash' && mode === 'customer' && !cashReported ? <Button label={t('reportCash')} icon="wallet" onPress={recordPayment} /> : null}
            {job.paymentMethod === 'cash' && mode === 'customer' && cashReported ? <Text style={styles.paymentHintText}>{t('waitingCashConfirmation')}</Text> : null}
            {job.paymentMethod === 'cash' && mode === 'provider' && cashReported ? <Button label={t('cashPaid')} icon="check" onPress={recordPayment} /> : null}
            {job.paymentMethod === 'digital' && mode === 'customer' ? <><View style={styles.demoInfo}><Icon name="info" size={16} color={C.info} /><Text style={styles.demoInfoText}>{t('paymentMock')}</Text></View><Button label={t('digitalPaid')} icon="credit-card" onPress={recordPayment} /></> : null}
            {job.paymentMethod === 'cash' && mode === 'provider' && !cashReported ? <Text style={styles.paymentHintText}>El cliente todavía no ha informado el pago.</Text> : null}
          </View>
        ) : null}
        {job.status === 'completed' && paymentRecorded ? <View style={styles.successPanel}><Icon name="circle-check" size={22} color={C.success} /><Text style={styles.successText}>{t('completed')} · {money(job.price)}</Text><Button label="Calificar servicio" icon="star" onPress={() => setPage('rate')} /><Button label={t('newJob')} icon="plus" variant="secondary" onPress={startNewJob} /></View> : null}
      </View>
    );
  };

  const ZONES = ['San Isidro', 'Miraflores', 'Barranco'];
  const designPros: DesignPro[] = PROVIDERS.map((pro, index) => ({ id: pro.id, name: pro.name, trade: pro.trade, rating: pro.rating, jobs: pro.jobs, distance: pro.distance, initials: pro.initials, tint: pro.tint, zone: ZONES[index % ZONES.length] }));
  const selectedPro = designPros.find((pro) => pro.id === proId) ?? designPros[0];
  const openPro = (id: string) => { setProId(id); setPage('pro'); };
  const renderSearch = () => <SearchProfessionalsScreen pros={designPros} onBack={() => setPage('home')} onOpenPro={openPro} />;
  const renderCategories = () => <CategoriesScreen categories={CATEGORIES} onBack={() => setPage('home')} onPick={(name) => { setCategory(name); setPage('create'); }} />;
  const renderProProfile = () => <ProfessionalProfileScreen pro={selectedPro} onBack={() => setPage('search')} onRequest={startNewJob} />;
  const renderRate = () => <RateServiceScreen pro={designPros.find((pro) => pro.id === (job?.activeProvider?.id ?? proId)) ?? selectedPro} jobTitle={job?.title ?? 'Servicio completado'} amount={money(job?.price ?? 0)} onBack={() => setPage('job')} onDone={() => setPage('home')} />;

  const renderCustomerHome = () => (
    <>
      <View style={[styles.hero, isTablet && styles.heroTablet]}>
        <View style={styles.heroCopy}>
          <View style={styles.heroTopBar}>
            <View style={styles.heroLocation}><Icon name="map-pin" size={15} color="#FFFFFF" /><Text style={styles.heroLocationText}>{t('cityName')}</Text></View>
            <Pressable accessibilityRole="button" accessibilityLabel="Notificaciones" onPress={() => setToast(t('support'))} style={styles.heroBell}><Icon name="bell" size={19} color="#FFFFFF" /><View style={styles.heroBellDot} /></Pressable>
          </View>
          <Text style={[styles.heroTitle, rtl]}>{t('hello')}</Text>
          <Text style={[styles.heroSubtitle, rtl]}>{t('subtitle')}</Text>
          <Button label={t('post')} icon="plus" onPress={startNewJob} />
          <View style={styles.heroTrustRow}>
            <View style={styles.heroTrustItem}><Icon name="check" size={13} color="#C2FFFD" /><Text style={styles.heroTrustText}>{t('yourPrice')}</Text></View>
            <View style={styles.heroTrustItem}><Icon name="shield-check" size={13} color="#C2FFFD" /><Text style={styles.heroTrustText}>{t('secure')}</Text></View>
          </View>
        </View>
        {!isMobile ? (
          <View style={styles.heroArt}>
            <View style={styles.artCircleLarge} />
            <View style={styles.artCircleSmall} />
            <View style={styles.artMainTile}><View style={styles.artHouse}><Icon name="house" size={58} color={C.primary} /></View><Text style={styles.artTileTitle}>Trabajo publicado</Text><Text style={styles.artTileAmount}>S/ 80.00</Text><View style={styles.artTileDivider} /><View style={styles.artTileStatus}><Icon name="circle-check" color={C.success} size={15} /><Text style={styles.artTileStatusText}>Precio aceptado</Text></View></View>
            <View style={styles.artFloatTop}><Icon name="wrench" color={C.primary} size={20} /></View>
            <View style={styles.artFloatBottom}><Icon name="shield-check" color={C.info} size={21} /></View>
          </View>
        ) : null}
      </View>
      <View style={styles.searchFloat}><View style={styles.searchBar}><Icon name="search" size={19} color={C.inkSubtle} /><TextInput accessibilityLabel={t('search')} value={searchText} onChangeText={setSearchText} placeholder={t('search')} placeholderTextColor={C.inkSubtle} style={styles.searchInput} /><View style={styles.locationBadge}><Icon name="map-pin" size={14} color={C.primary} /><Text style={styles.locationBadgeText}>Cusco</Text></View></View></View>
      <View style={styles.quickGrid}>
        {([{ icon: 'briefcase' as IconName, label: 'Publicar Trabajo', action: startNewJob }, { icon: 'users' as IconName, label: 'Buscar Profesionales', action: () => setPage('search') }, { icon: 'clipboard' as IconName, label: 'Mis Trabajos', action: () => setPage(job ? 'job' : 'home') }]).map((tile) => (
          <Pressable key={tile.label} accessibilityRole="button" accessibilityLabel={tile.label} onPress={tile.action} style={({ pressed }) => [styles.quickTile, pressed && styles.cardPressed]}>
            <View style={styles.quickIcon}><Icon name={tile.icon} size={22} color={C.primary} /></View>
            <Text style={styles.quickLabel}>{tile.label}</Text>
          </Pressable>
        ))}
      </View>
      <SectionHeading title="Profesionales Destacados" action="Ver todos" onAction={() => setPage('search')} />
      <View style={styles.featuredList}>
        {PROVIDERS.map((pro) => (
          <Pressable key={pro.id} accessibilityRole="button" accessibilityLabel={pro.name} onPress={() => openPro(pro.id)} style={styles.featuredCard}>
            <ProviderAvatar provider={pro} size={56} />
            <View style={styles.featuredBody}>
              <Text style={styles.featuredName}>{pro.name}</Text>
              <Text style={styles.featuredTrade}>{pro.trade} · {pro.distance}</Text>
              <View style={styles.featuredMeta}>
                <View style={styles.ratingRow}><Icon name="star" size={15} color={C.accent} /><Text style={styles.ratingValue}>{pro.rating.toFixed(1)}</Text><Text style={styles.ratingCount}>({pro.jobs} reseñas)</Text></View>
                <View style={styles.availableBadge}><View style={styles.availableDot} /><Text style={styles.availableText}>Disponible</Text></View>
              </View>
            </View>
          </Pressable>
        ))}
      </View>
      <SectionHeading title={t('popular')} subtitle={t('popularSub')} action={t('viewAll')} onAction={() => setPage('categories')} />
      <View style={styles.categoryGrid}>
        {visibleCategories.map((item) => <CategoryCard key={item.key} item={item} count={item.key === 'plumbing' ? '12 profesionales' : item.key === 'electricity' ? '8 profesionales' : item.key === 'repairs' ? '19 profesionales' : item.key === 'cleaning' ? '24 profesionales' : item.key === 'painting' ? '7 profesionales' : '6 profesionales'} onPress={() => { setCategory(item.name); setPage('create'); }} />)}
        {visibleCategories.length === 0 ? <Text style={styles.noResults}>No encontramos esa categoría. Prueba con otra palabra.</Text> : null}
      </View>
      <SectionHeading title={t('recent')} subtitle="Tus solicitudes y su estado actual." action={job ? t('viewAll') : undefined} onAction={() => setPage('job')} />
      {job ? (
        <Pressable accessibilityRole="button" onPress={() => setPage('job')} style={({ pressed }) => [styles.jobPreview, pressed && styles.cardPressed]}>
          <View style={styles.jobPreviewIcon}><Icon name="wrench" color={C.primary} size={22} /></View>
          <View style={styles.jobPreviewCopy}><Text style={styles.jobPreviewTitle}>{job.title}</Text><Text style={styles.jobPreviewMeta}>{job.id} · {job.city} · {job.createdAt}</Text></View>
          <View style={styles.jobPreviewRight}><Text style={styles.jobPreviewPrice}>{money(job.price)}</Text><Pill tone={job.status === 'completed' ? 'green' : job.status === 'candidate_pending' ? 'amber' : 'blue'}>{job.status === 'searching' ? t('statusSearch') : job.status === 'candidate_pending' ? t('statusPending') : job.status === 'completed' ? t('completed') : t('statusConfirmed')}</Pill></View>
        </Pressable>
      ) : (
        <View style={styles.emptyCard}><View style={styles.emptyIconBox}><Icon name="clipboard" color={C.primary} size={25} /></View><Text style={styles.emptyTitle}>{t('noJob')}</Text><Text style={styles.emptySubtitle}>Publica tu primera solicitud y recibe profesionales interesados.</Text><Button label={t('post')} icon="plus" variant="secondary" onPress={startNewJob} /></View>
      )}
      <View style={styles.trustStrip}>
        <View style={styles.trustItem}><Icon name="check" size={15} color={C.primary} /><Text style={styles.trustText}>Sin llamadas ni cotizaciones interminables</Text></View>
        <View style={styles.trustItem}><Icon name="wallet" size={15} color={C.primary} /><Text style={styles.trustText}>Tu decides cuánto pagar</Text></View>
        <View style={styles.trustItem}><Icon name="user" size={15} color={C.primary} /><Text style={styles.trustText}>Tú confirmas al profesional</Text></View>
      </View>
      <SectionHeading title={t('steps')} />
      <View style={styles.stepsGrid}>
        {[{ icon: 'clipboard' as IconName, title: t('stepOne'), sub: t('stepOneSub'), n: '01' }, { icon: 'users' as IconName, title: t('stepTwo'), sub: t('stepTwoSub'), n: '02' }, { icon: 'check' as IconName, title: t('stepThree'), sub: t('stepThreeSub'), n: '03' }].map((step) => <View key={step.n} style={styles.stepCard}><Text style={styles.stepNumber}>{step.n}</Text><View style={styles.stepIcon}><Icon name={step.icon} color={C.primary} size={20} /></View><Text style={styles.stepTitle}>{step.title}</Text><Text style={styles.stepSubtitle}>{step.sub}</Text></View>)}
      </View>
    </>
  );

  const renderProviderHome = () => (
    <>
      <View style={styles.providerHero}>
        <View style={styles.providerHeroCopy}><Pill tone="green">WORKNOW PRO</Pill><Text style={[styles.heroTitle, styles.providerHeroTitle, rtl]}>{t('providerTitle')}</Text><Text style={[styles.heroSubtitle, styles.providerHeroSubtitle, rtl]}>{t('providerSub')}</Text></View>
        <View style={styles.availabilityCard}><View style={[styles.availabilityDot, providerAvailable && styles.availabilityDotOn]} /><Text style={styles.availabilityLabel}>{providerAvailable ? t('online') : t('offline')}</Text><Switch accessibilityLabel={t('online')} value={providerAvailable} onValueChange={setProviderAvailable} trackColor={{ true: '#7BD5D4', false: '#879392' }} thumbColor={providerAvailable ? C.primary : '#F3F4F6'} /></View>
      </View>
      <View style={styles.metricsGrid}>
        <MetricCard icon="wallet" value="S/ 2,480" label={t('income')} />
        <MetricCard icon="briefcase" value="8" label={t('active')} tone="blue" />
        <MetricCard icon="star" value="4.9 / 5" label={t('rating')} tone="amber" />
      </View>
      <SectionHeading title={t('availableJobs')} subtitle="Solicitudes compatibles en tu zona de servicio." action={t('viewMap')} onAction={() => setToast('La integración de mapas se activará en una fase posterior.')} />
      {job && job.status === 'searching' ? (
        <View style={styles.requestCard}>
          <View style={styles.requestHeader}><Pill tone="blue">{job.category}</Pill><Text style={styles.requestPrice}>{money(job.price)}</Text></View>
          <Text style={styles.requestTitle}>{job.title}</Text>
          <Text style={styles.requestDescription}>{job.description}</Text>
          <View style={styles.requestMeta}><View style={styles.requestMetaItem}><Icon name="map-pin" size={15} color={C.inkSubtle} /><Text style={styles.requestMetaText}>{job.city}</Text></View><View style={styles.requestMetaItem}><Icon name="clock" size={15} color={C.inkSubtle} /><Text style={styles.requestMetaText}>{t('today')}</Text></View></View>
          <View style={styles.requestFooter}><Text style={styles.requestFooterHint}>El cliente ofrece este precio. No hay negociación en esta etapa.</Text><Button label={t('takeJob')} icon="arrow-right" onPress={takePriority} disabled={!providerAvailable} /></View>
        </View>
      ) : job && job.status === 'candidate_pending' ? (
        <View style={styles.noticeCard}><View style={styles.noticeIcon}><Icon name="clock" size={20} color={C.warning} /></View><View style={styles.noticeCopy}><Text style={styles.noticeTitle}>{t('waitingApproval')}</Text><Text style={styles.noticeSubtitle}>{t('queuePosition')}</Text><Button label={t('customerView')} variant="secondary" onPress={() => setRole('customer')} /></View></View>
      ) : job && job.status === 'completed' && job.paymentMethod === 'cash' && cashReported && !paymentRecorded ? (
        <View style={styles.noticeCard}><View style={styles.noticeIcon}><Icon name="wallet" size={20} color={C.primary} /></View><View style={styles.noticeCopy}><Text style={styles.noticeTitle}>{t('cashPaid')}</Text><Text style={styles.noticeSubtitle}>{job.title} · {money(job.price)}</Text><Button label={t('cashPaid')} icon="check" onPress={recordPayment} /></View></View>
      ) : job && !['completed'].includes(job.status) ? (
        <View style={styles.noticeCard}><View style={styles.noticeIcon}><Icon name="briefcase" size={20} color={C.primary} /></View><View style={styles.noticeCopy}><Text style={styles.noticeTitle}>{job.title}</Text><Text style={styles.noticeSubtitle}>{t('statusConfirmed')} · {money(job.price)}</Text><Button label="Abrir trabajo activo" variant="secondary" onPress={() => setPage('job')} /></View></View>
      ) : (
        <View style={styles.emptyCard}><View style={styles.emptyIconBox}><Icon name="map-pin" color={C.primary} size={24} /></View><Text style={styles.emptyTitle}>{t('noRequests')}</Text><Text style={styles.emptySubtitle}>Cuando un cliente publique una solicitud compatible, aparecerá aquí.</Text></View>
      )}
      <View style={styles.tipsCard}><View style={styles.tipsIcon}><Icon name="sparkles" color={C.primary} size={20} /></View><View style={styles.tipsCopy}><Text style={styles.tipsTitle}>{t('providerTips')}</Text><Text style={styles.tipsSubtitle}>{t('providerTipsSub')}</Text></View></View>
    </>
  );

  const renderAdmin = () => (
    <>
      <View style={styles.adminHero}><Pill tone="green">WORKNOW OPERATIONS</Pill><Text style={styles.adminHeroTitle}>Controla tu marketplace</Text><Text style={styles.adminHeroSubtitle}>{t('adminSub')}</Text></View>
      <View style={styles.metricsGrid}>
        <MetricCard icon="users" value={stats.customers.toString()} label={t('customers')} />
        <MetricCard icon="briefcase" value={stats.providers.toString()} label={t('providers')} tone="blue" />
        <MetricCard icon="chart" value={stats.requests.toString()} label={t('volume')} tone="amber" />
        <MetricCard icon="circle-check" value={stats.completed.toString()} label={t('completed')} />
      </View>
      <View style={styles.panel}>
        <SectionHeading title={t('recentOperations')} subtitle="Registros de ejemplo para la vista previa." />
        {[{ title: 'Reparación de grifo', status: 'Completado', tone: 'green' as const, amount: 'S/ 80.00' }, { title: 'Instalación eléctrica', status: 'En revisión', tone: 'amber' as const, amount: 'S/ 150.00' }, { title: 'Limpieza de departamento', status: 'Buscando', tone: 'blue' as const, amount: 'S/ 90.00' }].map((item) => <View key={item.title} style={styles.adminRow}><View style={styles.adminRowCopy}><Text style={styles.adminJobTitle}>{item.title}</Text><Text style={styles.adminJobSub}>Cusco · Hoy</Text></View><Pill tone={item.tone}>{item.status}</Pill><Text style={styles.adminAmount}>{item.amount}</Text></View>)}
      </View>
      <View style={styles.tipsCard}><View style={styles.tipsIcon}><Icon name="settings" color={C.primary} size={20} /></View><View style={styles.tipsCopy}><Text style={styles.tipsTitle}>Herramientas de administración</Text><Text style={styles.tipsSubtitle}>En producción: verificación de profesionales, gestión de usuarios, comisiones, reembolsos, disputas, categorías y auditoría.</Text></View></View>
    </>
  );

  const renderProfile = () => (
    <View style={styles.panel}>
      <View style={styles.pageHeader}>
        <View style={styles.pageHeaderCopy}>
          <Text style={styles.eyebrow}>WORKNOW / CUENTA</Text>
          <Text style={[styles.pageTitle, rtl]}>{t('profileTitle')}</Text>
          <Text style={[styles.pageSubtitle, rtl]}>{t('profileDescription')}</Text>
        </View>
      </View>
      <View style={styles.profileSummary}>
        <View style={styles.profileAvatarLarge}><Icon name="user" size={28} color={C.primary} /></View>
        <View style={styles.profileSummaryCopy}><Text style={styles.profileSummaryTitle}>{t('demoAccount')}</Text><Text style={styles.profileSummaryText}>WORKNOW Perú · {t(mode === 'customer' ? 'customer' : mode === 'provider' ? 'provider' : 'adminMode')}</Text><Pill tone="amber">{t('demo')}</Pill></View>
      </View>
      <View style={styles.profileSection}>
        <View style={styles.profileRow}><View style={styles.profileRowIcon}><Icon name="users" size={18} color={C.primary} /></View><View style={styles.profileRowCopy}><Text style={styles.profileRowTitle}>{t('accountRole')}</Text><Text style={styles.profileRowSub}>{t(mode === 'customer' ? 'customer' : mode === 'provider' ? 'provider' : 'adminMode')}</Text></View></View>
        <View style={styles.profileDivider} />
        <Pressable accessibilityRole="button" accessibilityLabel="Theme appearance" onPress={() => changeThemeMode(themeMode === 'system' ? 'light' : themeMode === 'light' ? 'dark' : 'system')} style={styles.profileRow}>
          <View style={styles.profileRowIcon}><Icon name="settings" size={18} color={C.primary} /></View>
          <View style={styles.profileRowCopy}>
            <Text style={styles.profileRowTitle}>{locale === 'he' ? 'מראה האפליקציה' : locale === 'en' ? 'App appearance' : 'Apariencia de la app'}</Text>
            <Text style={styles.profileRowSub}>{themeMode === 'system' ? (locale === 'he' ? 'לפי המכשיר' : locale === 'en' ? 'System' : 'Sistema') : themeMode === 'dark' ? (locale === 'he' ? 'כהה' : locale === 'en' ? 'Dark' : 'Oscuro') : (locale === 'he' ? 'בהיר' : locale === 'en' ? 'Light' : 'Claro')}</Text>
          </View>
          <View style={styles.themeModePill}><Text style={styles.themeModePillText}>{themeMode === 'system' ? 'AUTO' : themeMode.toUpperCase()}</Text></View>
        </Pressable>
        <View style={styles.profileDivider} />
        <Pressable accessibilityRole="button" onPress={() => setLocale((current) => current === 'es' ? 'en' : current === 'en' ? 'he' : 'es')} style={styles.profileRow}><View style={styles.profileRowIcon}><Icon name="globe" size={18} color={C.primary} /></View><View style={styles.profileRowCopy}><Text style={styles.profileRowTitle}>{t('preferredLanguage')}</Text><Text style={styles.profileRowSub}>{locale.toUpperCase()}</Text></View><Icon name="chevron-right" size={17} color={C.inkSubtle} /></Pressable>
        <View style={styles.profileDivider} />
        <View style={styles.profileRow}><View style={styles.profileRowIcon}><Icon name="map-pin" size={18} color={C.primary} /></View><View style={styles.profileRowCopy}><Text style={styles.profileRowTitle}>{t('serviceCity')}</Text><Text style={styles.profileRowSub}>{t('cityName')}</Text></View></View>
        <View style={styles.profileDivider} />
        <View style={styles.profileRow}><View style={styles.profileRowIcon}><Icon name="shield-check" size={18} color={C.primary} /></View><View style={styles.profileRowCopy}><Text style={styles.profileRowTitle}>{t('privacy')}</Text><Text style={styles.profileRowSub}>{t('privacySub')}</Text></View></View>
      </View>
      <Button label={t('contactSupport')} icon="message" variant="secondary" onPress={() => setToast(t('supportDemo'))} />
    </View>
  );

  const activeNav: { key: string; icon: IconName; action: () => void }[] = [
    { key: 'home', icon: 'home', action: () => setPage('home') },
    { key: 'jobs', icon: 'clipboard', action: () => setPage(job ? 'job' : 'home') },
    { key: 'profile', icon: 'user', action: () => setPage('profile') },
  ];

  const currentDate = new Date().toLocaleDateString(locale === 'he' ? 'he-IL' : locale === 'en' ? 'en-US' : 'es-PE', { weekday: 'long', day: 'numeric', month: 'long' });

  return (
    <SafeAreaView style={styles.safeArea}>
      <StatusBar barStyle={resolvedTheme === 'dark' ? 'light-content' : 'dark-content'} />
      <View style={[styles.appShell, isRtl && styles.rtlLayout]}>
        <View style={styles.topBar}>
          <Pressable accessibilityRole="button" accessibilityLabel="WORKNOW inicio" onPress={() => { setPage('home'); setMode('customer'); }} style={styles.brand}>
            <View style={styles.brandMark}><Text style={styles.brandMarkText}>W</Text></View>
            <View><Text style={styles.brandName}>WORKNOW</Text><Text style={styles.brandTag}>SERVICIOS CERCA DE TI</Text></View>
          </Pressable>
          <View style={styles.topbarRight}>
            {!isMobile ? <View style={styles.cityTag}><Icon name="map-pin" size={15} color={C.primary} /><Text style={styles.cityTagText}>{t('cityName')}</Text></View> : null}
            <Pressable accessibilityRole="button" accessibilityLabel={t('language')} onPress={() => setLocale((current) => current === 'es' ? 'en' : current === 'en' ? 'he' : 'es')} style={styles.languageButton}><Icon name="globe" size={16} color={C.inkMuted} /><Text style={styles.languageButtonText}>{locale.toUpperCase()}</Text></Pressable>
            <Pressable accessibilityRole="button" accessibilityLabel="Notificaciones" onPress={() => setToast('No tienes notificaciones nuevas en esta demostración.')} style={styles.notificationButton}><Icon name="bell" size={18} color={C.inkMuted} /><View style={styles.notificationDot} /></Pressable>
            {!isMobile ? <View style={styles.profileChip}><View style={styles.profileMini}><Text style={styles.profileMiniText}>{mode === 'provider' ? 'CM' : mode === 'admin' ? 'AD' : 'US'}</Text></View><Text style={styles.profileChipText}>{mode === 'provider' ? 'Carlos M.' : mode === 'admin' ? 'Admin' : 'Usuario'}</Text></View> : null}
          </View>
        </View>
        <View style={[styles.roleBar, isMobile && styles.roleBarMobile]}>
          <View style={styles.roleTabs}>
            {(['customer', 'provider', 'admin'] as Mode[]).map((item) => <Pressable key={item} accessibilityRole="tab" accessibilityState={{ selected: mode === item }} onPress={() => setRole(item)} style={[styles.roleTab, mode === item && styles.roleTabActive]}><Text style={[styles.roleTabText, mode === item && styles.roleTabTextActive]}>{item === 'customer' ? t('customer') : item === 'provider' ? t('provider') : t('adminMode')}</Text></Pressable>)}
          </View>
          {!isMobile ? <Text style={styles.roleBarHint}>{mode === 'customer' ? 'Encuentra ayuda para tu hogar' : mode === 'provider' ? 'Gestiona tus oportunidades' : 'Vista de operaciones'}</Text> : null}
        </View>
        <View style={[styles.bodyShell, isMobile && styles.bodyShellMobile]}>
          {!isMobile ? (
            <View style={[styles.sidebar, isTablet && styles.sidebarTablet]}>
              <Text style={styles.sidebarCaption}>MENÚ PRINCIPAL</Text>
              {activeNav.map((item) => <Pressable key={item.key} accessibilityRole="button" onPress={item.action} style={[styles.navItem, ((item.key === 'home' && ['home', 'create'].includes(page)) || (item.key === 'jobs' && page === 'job') || (item.key === 'profile' && page === 'profile')) && styles.navItemActive]}><Icon name={item.icon} size={18} color={((item.key === 'home' && ['home', 'create'].includes(page)) || (item.key === 'jobs' && page === 'job') || (item.key === 'profile' && page === 'profile')) ? C.primary : C.inkSubtle} /><Text style={[styles.navLabel, ((item.key === 'home' && ['home', 'create'].includes(page)) || (item.key === 'jobs' && page === 'job') || (item.key === 'profile' && page === 'profile')) && styles.navLabelActive]}>{t(item.key)}</Text></Pressable>)}
              <View style={styles.sidebarSpacer} />
              <View style={styles.sidebarHelp}><View style={styles.sidebarHelpIcon}><Icon name="help" size={18} color={C.primary} /></View><Text style={styles.sidebarHelpTitle}>{t('support')}</Text><Text style={styles.sidebarHelpText}>{t('supportSub')}</Text><Pressable accessibilityRole="button" onPress={() => setToast(t('supportDemo'))}><Text style={styles.sidebarHelpLink}>{t('contact')} →</Text></Pressable></View>
              <Text style={styles.sidebarVersion}>WORKNOW · PERÚ · DEMO 0.5</Text>
            </View>
          ) : null}
          <ScrollView style={styles.mainScroll} contentContainerStyle={[styles.mainContent, isDesktop && styles.mainContentDesktop, isMobile && styles.mainContentMobile]} showsVerticalScrollIndicator={false} keyboardShouldPersistTaps="handled">
            <View style={styles.mainTopLine}>
              <View style={styles.mainTopCopy}><Text style={styles.breadcrumb}>WORKNOW / {mode === 'customer' ? 'CLIENTE' : mode === 'provider' ? 'PROFESIONAL' : 'ADMIN'}</Text><Text style={styles.dateLine}>{t('cityName')} · {currentDate}</Text></View>
              <Pill tone="amber">{t('demo')}</Pill>
            </View>
            {page === 'search' ? renderSearch() : page === 'categories' ? renderCategories() : page === 'pro' ? renderProProfile() : page === 'rate' ? renderRate() : page === 'create' ? renderCreate() : page === 'profile' ? renderProfile() : page === 'job' ? (job ? (job.status === 'searching' || job.status === 'candidate_pending' ? renderCandidate() : renderConfirmedJob()) : <View style={styles.emptyCard}><Text style={styles.emptyTitle}>{t('noJob')}</Text><Button label={t('newJob')} icon="plus" onPress={startNewJob} /></View>) : mode === 'customer' ? renderCustomerHome() : mode === 'provider' ? renderProviderHome() : renderAdmin()}
            <View style={styles.footer}><Text style={styles.footerText}>WORKNOW · Perú</Text><Text style={styles.footerText}>Precios en soles peruanos (PEN)</Text></View>
          </ScrollView>
        </View>
        {isMobile ? <View style={styles.bottomNav}>{activeNav.map((item) => <Pressable key={item.key} accessibilityRole="button" onPress={item.action} style={styles.bottomNavItem}><Icon name={item.icon} size={19} color={(item.key === 'home' && ['home', 'create'].includes(page)) || (item.key === 'jobs' && page === 'job') || (item.key === 'profile' && page === 'profile') ? C.primary : C.inkSubtle} /><Text style={[styles.bottomNavText, ((item.key === 'home' && ['home', 'create'].includes(page)) || (item.key === 'jobs' && page === 'job') || (item.key === 'profile' && page === 'profile')) && styles.bottomNavTextActive]}>{t(item.key)}</Text></Pressable>)}</View> : null}
        {toast ? <View accessibilityRole="alert" style={styles.toast}><Icon name="info" size={17} color="#C2FFFD" /><Text style={styles.toastText}>{toast}</Text></View> : null}
        <View style={styles.demoBanner}><Icon name="info" size={14} color={C.warning} /><Text style={styles.demoBannerText}>{t('demoNote')}</Text></View>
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
  safeArea: { flex: 1, backgroundColor: C.canvas },
  authLoading: { flex: 1, alignItems: 'center', justifyContent: 'center', gap: 13, padding: 24 },
  appShell: { flex: 1, backgroundColor: C.canvas },
  bodyText: { color: C.ink, fontSize: 14 },
  topBar: { minHeight: 76, paddingHorizontal: 28, paddingVertical: 12, backgroundColor: C.surface, borderBottomWidth: 1, borderBottomColor: C.border, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 14 },
  brand: { flexDirection: 'row', alignItems: 'center', gap: 11, minWidth: 150 },
  brandMark: { width: 42, height: 42, borderRadius: 13, backgroundColor: C.navy, alignItems: 'center', justifyContent: 'center' },
  brandMarkText: { color: '#C2FFFD', fontSize: 24, fontWeight: '700', letterSpacing: -1 },
  brandName: { color: C.ink, fontSize: 19, fontWeight: '700', letterSpacing: 1.25 },
  brandTag: { color: C.inkSubtle, fontSize: 8, fontWeight: '600', letterSpacing: 1.05, marginTop: 2 },
  topbarRight: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  cityTag: { height: 39, paddingHorizontal: 12, backgroundColor: C.surfaceMuted, borderRadius: 10, flexDirection: 'row', alignItems: 'center', gap: 7 },
  cityTagText: { color: C.inkMuted, fontSize: 12, fontWeight: '700' },
  languageButton: { height: 39, paddingHorizontal: 11, borderWidth: 1, borderColor: C.border, borderRadius: 10, flexDirection: 'row', alignItems: 'center', gap: 6 },
  languageButtonText: { color: C.inkMuted, fontSize: 11, fontWeight: '600' },
  notificationButton: { width: 39, height: 39, borderWidth: 1, borderColor: C.border, borderRadius: 10, alignItems: 'center', justifyContent: 'center', position: 'relative' },
  notificationDot: { position: 'absolute', top: 8, right: 8, width: 6, height: 6, borderRadius: 3, backgroundColor: C.accent },
  profileChip: { height: 40, paddingLeft: 5, paddingRight: 12, backgroundColor: C.surfaceMuted, borderRadius: 22, flexDirection: 'row', alignItems: 'center', gap: 8 },
  profileMini: { width: 30, height: 30, borderRadius: 15, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  profileMiniText: { color: C.primary, fontSize: 10, fontWeight: '700' },
  profileChipText: { color: C.inkMuted, fontSize: 11, fontWeight: '700' },
  roleBar: { minHeight: 60, paddingHorizontal: 28, backgroundColor: C.surface, borderBottomWidth: 1, borderBottomColor: C.border, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 18 },
  roleBarMobile: { paddingHorizontal: 16, minHeight: 55 },
  roleTabs: { flexDirection: 'row', alignItems: 'center', backgroundColor: C.surfaceMuted, padding: 4, borderRadius: 9999, gap: 3 },
  roleTab: { minHeight: 36, paddingHorizontal: 15, borderRadius: 9999, alignItems: 'center', justifyContent: 'center' },
  roleTabActive: { backgroundColor: C.surface, ...tokens.shadow.card },
  roleTabText: { color: C.inkSubtle, fontSize: 12, fontWeight: '700' },
  roleTabTextActive: { color: C.primary, fontWeight: '700' },
  roleBarHint: { color: C.inkSubtle, fontSize: 11 },
  bodyShell: { flex: 1, flexDirection: 'row' },
  bodyShellMobile: { flexDirection: 'column' },
  sidebar: { width: 238, backgroundColor: C.surface, borderRightWidth: 1, borderRightColor: C.border, paddingHorizontal: 17, paddingTop: 25, paddingBottom: 15 },
  sidebarTablet: { width: 190, paddingHorizontal: 12 },
  sidebarCaption: { color: C.inkSubtle, fontSize: 9, letterSpacing: 1.15, fontWeight: '700', marginHorizontal: 11, marginBottom: 13 },
  navItem: { minHeight: 47, borderRadius: 11, flexDirection: 'row', alignItems: 'center', gap: 12, paddingHorizontal: 12, marginBottom: 5 },
  navItemActive: { backgroundColor: C.primarySoft },
  navLabel: { color: C.inkMuted, fontSize: 12, fontWeight: '700' },
  navLabelActive: { color: C.primary, fontWeight: '700' },
  sidebarSpacer: { flex: 1 },
  sidebarHelp: { backgroundColor: C.surfaceMuted, borderRadius: 15, padding: 14, marginBottom: 18 },
  sidebarHelpIcon: { width: 31, height: 31, borderRadius: 10, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center', marginBottom: 10 },
  sidebarHelpTitle: { color: C.ink, fontSize: 12, fontWeight: '700' },
  sidebarHelpText: { color: C.inkSubtle, fontSize: 10, lineHeight: 15, marginTop: 4, marginBottom: 10 },
  sidebarHelpLink: { color: C.primary, fontSize: 10, fontWeight: '700' },
  sidebarVersion: { color: C.inkSubtle, fontSize: 8, letterSpacing: 0.6 },
  mainScroll: { flex: 1 },
  mainContent: { paddingHorizontal: 20, paddingTop: 22, paddingBottom: 45, gap: 22 },
  mainContentDesktop: { width: '100%', maxWidth: 1220, alignSelf: 'center', paddingHorizontal: 34, paddingTop: 28, gap: 26 },
  mainContentMobile: { paddingHorizontal: 16, paddingTop: 17, paddingBottom: 28, gap: 19 },
  mainTopLine: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
  mainTopCopy: { flex: 1 },
  breadcrumb: { color: C.inkSubtle, fontSize: 9, letterSpacing: 1.2, fontWeight: '700' },
  dateLine: { color: C.inkMuted, fontSize: 11, fontWeight: '600', marginTop: 4 },
  pill: { alignSelf: 'flex-start', borderRadius: 999, paddingHorizontal: 10, paddingVertical: 6, flexDirection: 'row', alignItems: 'center', gap: 5 },
  pillNeutral: { backgroundColor: C.surfaceMuted },
  pillGreen: { backgroundColor: C.successSoft },
  pillBlue: { backgroundColor: C.infoSoft },
  pillAmber: { backgroundColor: C.warningSoft },
  pillRed: { backgroundColor: C.dangerSoft },
  pillText: { fontSize: 10, fontWeight: '600' },
  pillTextNeutral: { color: C.inkMuted },
  pillTextGreen: { color: C.success },
  pillTextBlue: { color: C.info },
  pillTextAmber: { color: C.warning },
  pillTextRed: { color: C.danger },
  hero: { backgroundColor: C.navy, borderRadius: 24, minHeight: 300, padding: 30, flexDirection: 'row', alignItems: 'stretch', overflow: 'hidden', gap: 24 },
  heroTablet: { padding: 23, minHeight: 265 },
  heroCopy: { flex: 1, alignItems: 'flex-start', justifyContent: 'center', gap: 14, zIndex: 1 },
  heroTitle: { color: '#FFFFFF', fontSize: 36, fontWeight: '700', lineHeight: 42, letterSpacing: -0.5, maxWidth: 530 },
  heroSubtitle: { color: C.heroSubtitle, fontSize: 14, lineHeight: 22, maxWidth: 490 },
  heroTrustRow: { flexDirection: 'row', flexWrap: 'wrap', gap: 16, marginTop: 4 },
  heroTrustItem: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  heroTrustText: { color: C.heroTrust, fontSize: 10, fontWeight: '700' },
  heroArt: { width: '38%', minWidth: 270, position: 'relative', alignItems: 'center', justifyContent: 'center' },
  artCircleLarge: { position: 'absolute', width: 260, height: 260, borderRadius: 130, backgroundColor: C.navySoft, right: 7, top: 5 },
  artCircleSmall: { position: 'absolute', width: 155, height: 155, borderRadius: 78, backgroundColor: C.primarySoft, left: 2, bottom: 0 },
  artMainTile: { width: 210, minHeight: 214, backgroundColor: '#FFFFFF', borderRadius: 19, padding: 17, zIndex: 2, ...tokens.shadow.float },
  artHouse: { width: 72, height: 65, backgroundColor: C.primarySoft, borderRadius: 15, alignItems: 'center', justifyContent: 'center', marginBottom: 14 },
  artTileTitle: { color: C.inkMuted, fontSize: 10, fontWeight: '600' },
  artTileAmount: { color: C.ink, fontSize: 24, fontWeight: '700', marginTop: 4, fontVariant: ['tabular-nums'] },
  artTileDivider: { height: 1, backgroundColor: C.border, marginVertical: 12 },
  artTileStatus: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  artTileStatusText: { color: C.success, fontSize: 10, fontWeight: '600' },
  artFloatTop: { position: 'absolute', top: 13, right: 2, zIndex: 3, width: 48, height: 48, borderRadius: 15, backgroundColor: '#FFFFFF', alignItems: 'center', justifyContent: 'center', ...tokens.shadow.float },
  artFloatBottom: { position: 'absolute', bottom: 18, left: 2, zIndex: 3, width: 48, height: 48, borderRadius: 15, backgroundColor: '#FFFFFF', alignItems: 'center', justifyContent: 'center', ...tokens.shadow.float },
  heroTopBar: { alignSelf: 'stretch', flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 10, marginBottom: 6 },
  heroLocation: { height: 36, paddingHorizontal: 14, borderRadius: 9999, backgroundColor: C.navySoft, flexDirection: 'row', alignItems: 'center', gap: 6 },
  heroLocationText: { color: '#FFFFFF', fontSize: 12, fontWeight: '600' },
  heroBell: { width: 40, height: 40, borderRadius: 20, backgroundColor: 'rgba(255,255,255,0.2)', alignItems: 'center', justifyContent: 'center' },
  heroBellDot: { position: 'absolute', top: 8, right: 9, width: 10, height: 10, borderRadius: 5, backgroundColor: '#F59E0B', borderWidth: 2, borderColor: C.navy },
  searchFloat: { marginTop: -42, zIndex: 3 },
  quickGrid: { flexDirection: 'row', gap: 12 },
  quickTile: { flex: 1, minHeight: 104, backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, paddingVertical: 14, paddingHorizontal: 8, alignItems: 'center', justifyContent: 'center', gap: 10, ...tokens.shadow.card },
  quickIcon: { width: 42, height: 42, borderRadius: 12, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  quickLabel: { color: C.ink, fontSize: 12, fontWeight: '600', textAlign: 'center' },
  featuredList: { gap: 12 },
  featuredCard: { backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, padding: 16, flexDirection: 'row', alignItems: 'flex-start', gap: 14, ...tokens.shadow.card },
  featuredBody: { flex: 1, minWidth: 0, gap: 3 },
  featuredName: { color: C.ink, fontSize: 16, fontWeight: '600' },
  featuredTrade: { color: C.inkMuted, fontSize: 12 },
  featuredMeta: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8, marginTop: 8, flexWrap: 'wrap' },
  ratingRow: { flexDirection: 'row', alignItems: 'center', gap: 4 },
  ratingValue: { color: C.ink, fontSize: 12, fontWeight: '600', fontVariant: ['tabular-nums'] },
  ratingCount: { color: C.inkMuted, fontSize: 12, fontVariant: ['tabular-nums'] },
  availableBadge: { flexDirection: 'row', alignItems: 'center', gap: 6, paddingHorizontal: 10, paddingVertical: 5, borderRadius: 9999, backgroundColor: C.successSoft },
  availableDot: { width: 6, height: 6, borderRadius: 3, backgroundColor: C.success },
  availableText: { color: C.success, fontSize: 11, fontWeight: '600' },
  trustStrip: { paddingVertical: 13, paddingHorizontal: 18, backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 14, flexDirection: 'row', flexWrap: 'wrap', gap: 17, justifyContent: 'space-between' },
  trustItem: { flexDirection: 'row', alignItems: 'center', gap: 7 },
  trustText: { color: C.inkMuted, fontSize: 10, fontWeight: '700' },
  searchBar: { height: 54, paddingHorizontal: 20, backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 9999, ...tokens.shadow.card, flexDirection: 'row', alignItems: 'center', gap: 11 },
  searchInput: { flex: 1, color: C.ink, fontSize: 13, minWidth: 0,  },
  locationBadge: { backgroundColor: C.primarySoft, borderRadius: 9999, paddingHorizontal: 10, paddingVertical: 7, flexDirection: 'row', alignItems: 'center', gap: 6 },
  locationBadgeText: { color: C.primary, fontSize: 10, fontWeight: '700' },
  sectionHeading: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 14 },
  sectionHeadingCopy: { flex: 1, gap: 4 },
  sectionTitle: { color: C.ink, fontSize: 19, fontWeight: '700', letterSpacing: -0.3 },
  sectionSubtitle: { color: C.inkSubtle, fontSize: 11, lineHeight: 16 },
  textAction: { flexDirection: 'row', alignItems: 'center', gap: 4, paddingVertical: 8, paddingHorizontal: 2 },
  textActionText: { color: C.primary, fontSize: 11, fontWeight: '700' },
  categoryGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
  categoryCard: { flexGrow: 1, flexBasis: '30%', minWidth: 210, backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, padding: 17, ...tokens.shadow.card },
  cardPressed: { opacity: 0.88 },
  categoryIconBox: { width: 43, height: 43, borderRadius: 13, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center', marginBottom: 15 },
  categoryName: { color: C.ink, fontSize: 14, fontWeight: '700' },
  categoryHelper: { color: C.inkSubtle, fontSize: 10, marginTop: 5, minHeight: 15 },
  categoryFooter: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: 15, paddingTop: 11, borderTopWidth: 1, borderTopColor: C.border },
  categoryCount: { color: C.inkMuted, fontSize: 10, fontWeight: '700' },
  noResults: { color: C.inkMuted, fontSize: 12, padding: 15 },
  jobPreview: { backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, padding: 15, flexDirection: 'row', alignItems: 'center', gap: 12 },
  jobPreviewIcon: { width: 48, height: 48, borderRadius: 14, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  jobPreviewCopy: { flex: 1, minWidth: 0 },
  jobPreviewTitle: { color: C.ink, fontSize: 13, fontWeight: '700', marginBottom: 5 },
  jobPreviewMeta: { color: C.inkSubtle, fontSize: 10 },
  jobPreviewRight: { alignItems: 'flex-end', gap: 6 },
  jobPreviewPrice: { color: C.primary, fontSize: 15, fontWeight: '700', fontVariant: ['tabular-nums'] },
  emptyCard: { padding: 25, borderRadius: 17, backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, alignItems: 'center', gap: 10 },
  emptyIconBox: { width: 53, height: 53, borderRadius: 17, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  emptyTitle: { color: C.ink, fontSize: 15, fontWeight: '700', textAlign: 'center' },
  emptySubtitle: { color: C.inkSubtle, fontSize: 11, lineHeight: 17, textAlign: 'center', maxWidth: 390 },
  stepsGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
  stepCard: { flexGrow: 1, flexBasis: '30%', minWidth: 180, backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 16, padding: 18 },
  stepNumber: { color: C.inkSubtle, fontSize: 10, fontWeight: '700', letterSpacing: 1 },
  stepIcon: { width: 38, height: 38, borderRadius: 12, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center', marginTop: 12, marginBottom: 12 },
  stepTitle: { color: C.ink, fontSize: 14, fontWeight: '700' },
  stepSubtitle: { color: C.inkSubtle, fontSize: 10, lineHeight: 16, marginTop: 6 },
  panel: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 16, padding: 24, gap: 20, ...tokens.shadow.card },
  pageHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'flex-start', gap: 14 },
  pageHeaderCopy: { flex: 1 },
  eyebrow: { color: C.primary, fontSize: 10, fontWeight: '700', letterSpacing: 1.2, marginBottom: 8 },
  pageTitle: { color: C.ink, fontSize: 28, lineHeight: 34, fontWeight: '700', letterSpacing: -0.6, marginBottom: 5 },
  pageSubtitle: { color: C.inkSubtle, fontSize: 12, lineHeight: 18 },
  formLayout: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'flex-start', gap: 24 },
  formLayoutTablet: { flexDirection: 'column' },
  formMain: { flex: 1.4, minWidth: 290, gap: 10 },
  formAside: { flex: 1, minWidth: 275, gap: 12 },
  fieldLabel: { color: C.ink, fontSize: 12, fontWeight: '700', marginTop: 5 },
  input: { minHeight: 49, borderWidth: 1, borderColor: C.borderStrong, borderRadius: 12, backgroundColor: C.surface, paddingHorizontal: 14, color: C.ink, fontSize: 13 },
  textArea: { minHeight: 125, paddingTop: 14 },
  inputWithIcon: { minHeight: 49, borderWidth: 1, borderColor: C.borderStrong, borderRadius: 12, backgroundColor: C.surface, paddingHorizontal: 13, flexDirection: 'row', alignItems: 'center', gap: 9 },
  inputText: { flex: 1, color: C.ink, fontSize: 13, minWidth: 0,  },
  categorySelectGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 9, marginBottom: 5 },
  categorySelect: { minHeight: 51, flexGrow: 1, flexBasis: '31%', minWidth: 136, paddingHorizontal: 10, paddingVertical: 9, borderWidth: 1, borderColor: C.border, borderRadius: 11, backgroundColor: C.surface, flexDirection: 'row', alignItems: 'center', gap: 8 },
  categorySelectActive: { backgroundColor: C.primarySoft, borderColor: C.primary },
  categorySelectIcon: { width: 29, height: 29, borderRadius: 9, alignItems: 'center', justifyContent: 'center', backgroundColor: C.surfaceMuted },
  categorySelectIconActive: { backgroundColor: C.primary },
  categorySelectText: { flex: 1, color: C.inkMuted, fontSize: 10, fontWeight: '600' },
  categorySelectTextActive: { color: C.primary },
  offerCard: { backgroundColor: C.primarySoft, borderRadius: 17, borderWidth: 1, borderColor: C.border, padding: 19, gap: 8 },
  offerEyebrow: { color: C.primary, fontSize: 9, fontWeight: '700', letterSpacing: 1.1 },
  offerHeading: { color: C.ink, fontSize: 16, fontWeight: '700' },
  offerInputRow: { flexDirection: 'row', alignItems: 'center', gap: 8, marginTop: 4 },
  offerCurrency: { color: C.primary, fontSize: 25, fontWeight: '700' },
  offerInput: { flex: 1, color: C.primary, fontSize: 34, lineHeight: 42, fontWeight: '700', padding: 0, fontVariant: ['tabular-nums'],  },
  offerHint: { color: C.inkMuted, fontSize: 10, lineHeight: 16 },
  paymentOption: { minHeight: 73, borderWidth: 1, borderColor: C.border, borderRadius: 13, padding: 11, flexDirection: 'row', alignItems: 'center', gap: 11 },
  paymentOptionActive: { borderColor: C.primary, backgroundColor: C.primarySoft },
  paymentIconBox: { width: 39, height: 39, borderRadius: 12, backgroundColor: C.surfaceMuted, alignItems: 'center', justifyContent: 'center' },
  paymentIconBoxActive: { backgroundColor: C.primarySoft },
  paymentCopy: { flex: 1, gap: 3 },
  paymentTitle: { color: C.ink, fontSize: 12, fontWeight: '700' },
  paymentHint: { color: C.inkSubtle, fontSize: 9, lineHeight: 13 },
  radioOuter: { width: 18, height: 18, borderRadius: 9, borderWidth: 1.5, borderColor: C.borderStrong, alignItems: 'center', justifyContent: 'center' },
  radioOuterActive: { borderColor: C.primary },
  radioInner: { width: 8, height: 8, borderRadius: 4, backgroundColor: C.primary },
  reassuranceBox: { padding: 12, borderRadius: 12, backgroundColor: C.surfaceMuted, flexDirection: 'row', alignItems: 'flex-start', gap: 9 },
  reassuranceText: { flex: 1, color: C.inkMuted, fontSize: 10, lineHeight: 15 },
  secureNote: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  secureNoteText: { color: C.inkSubtle, fontSize: 9, lineHeight: 14, flex: 1 },
  demoInfo: { padding: 11, borderRadius: 11, backgroundColor: C.infoSoft, flexDirection: 'row', alignItems: 'flex-start', gap: 8 },
  demoInfoText: { flex: 1, color: C.info, fontSize: 10, lineHeight: 15 },
  errorBox: { borderRadius: 10, backgroundColor: C.dangerSoft, padding: 11, flexDirection: 'row', alignItems: 'center', gap: 8 },
  errorText: { color: C.danger, fontSize: 10, flex: 1 },
  button: { minHeight: 48, paddingHorizontal: 20, borderRadius: 9999, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 9 },
  buttonPrimary: { backgroundColor: C.primary },
  buttonSecondary: { backgroundColor: C.surfaceMuted, borderWidth: 1, borderColor: C.border },
  buttonDanger: { backgroundColor: C.dangerSoft, borderWidth: 1, borderColor: C.dangerSoft },
  buttonQuiet: { backgroundColor: 'transparent' },
  buttonDisabled: { opacity: 0.45 },
  buttonPressed: { opacity: 0.82 },
  focusRing: { borderWidth: 2, borderColor: C.primary },
  buttonText: { fontSize: 12, fontWeight: '700' },
  buttonTextPrimary: { color: '#FFFFFF' },
  buttonTextSecondary: { color: C.inkMuted },
  buttonTextDanger: { color: C.danger },
  waitingPanel: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 21, padding: 28, alignItems: 'center', gap: 14, ...tokens.shadow.card },
  waitingIcon: { width: 64, height: 64, borderRadius: 20, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  waitingTitle: { color: C.ink, fontSize: 22, fontWeight: '700', textAlign: 'center' },
  waitingSubtitle: { color: C.inkSubtle, fontSize: 12, lineHeight: 18, textAlign: 'center', maxWidth: 450 },
  waitingSummary: { width: '100%', backgroundColor: C.surfaceMuted, borderRadius: 14, padding: 16, alignItems: 'center', gap: 5, marginVertical: 4 },
  summaryLabel: { color: C.inkSubtle, fontSize: 9, fontWeight: '700', letterSpacing: 1 },
  summaryJob: { color: C.ink, fontSize: 14, fontWeight: '700' },
  summaryMeta: { color: C.inkSubtle, fontSize: 10 },
  summaryAmount: { color: C.primary, fontSize: 21, fontWeight: '700', marginTop: 4 },
  candidateHeader: { flexDirection: 'row', alignItems: 'flex-start', justifyContent: 'space-between', gap: 20 },
  candidateCopy: { flex: 1, gap: 9 },
  timerPanel: { minWidth: 142, backgroundColor: C.warningSoft, padding: 13, borderRadius: 14, alignItems: 'center', gap: 6 },
  timerHead: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  timerCaption: { color: C.warning, fontSize: 9, fontWeight: '600' },
  timerValue: { color: C.warning, fontSize: 25, fontWeight: '700', fontVariant: ['tabular-nums'] },
  timerTrack: { height: 4, width: '100%', backgroundColor: C.warningSoft, borderRadius: 4, overflow: 'hidden' },
  timerFill: { height: 4, backgroundColor: C.accent, borderRadius: 4 },
  candidateCard: { borderWidth: 1, borderColor: C.border, borderRadius: 17, padding: 18, gap: 15, backgroundColor: C.surface },
  providerIdentity: { flexDirection: 'row', alignItems: 'center', gap: 14 },
  providerIdentityCopy: { flex: 1, gap: 5 },
  avatar: { alignItems: 'center', justifyContent: 'center' },
  avatarText: { color: C.ink, fontWeight: '700' },
  nameAndVerify: { flexDirection: 'row', alignItems: 'center', flexWrap: 'wrap', gap: 8 },
  providerName: { color: C.ink, fontSize: 15, fontWeight: '700' },
  providerTrade: { color: C.inkSubtle, fontSize: 11 },
  ratingMeta: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  ratingText: { color: C.ink, fontSize: 10, fontWeight: '700' },
  dotSeparator: { color: C.inkSubtle, fontSize: 11 },
  providerMetaText: { color: C.inkSubtle, fontSize: 10 },
  candidateDivider: { height: 1, backgroundColor: C.border },
  providerFacts: { flexDirection: 'row', justifyContent: 'space-between', flexWrap: 'wrap', gap: 14 },
  providerFact: { flex: 1, minWidth: 100, gap: 5 },
  providerFactLabel: { color: C.inkSubtle, fontSize: 9 },
  providerFactValue: { color: C.ink, fontSize: 12, fontWeight: '700' },
  queueExplanation: { backgroundColor: C.infoSoft, borderRadius: 12, padding: 13, flexDirection: 'row', alignItems: 'flex-start', gap: 9 },
  queueExplanationText: { flex: 1, color: C.info, fontSize: 10, lineHeight: 16 },
  actionRow: { flexDirection: 'row', gap: 11 },
  actionFlex: { flex: 1 },
  roleNotice: { borderRadius: 13, backgroundColor: C.warningSoft, padding: 14, flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 10 },
  roleNoticeText: { color: C.warning, fontSize: 11, fontWeight: '600', flex: 1, minWidth: 150 },
  confirmedHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 16 },
  confirmedCopy: { flex: 1, gap: 7 },
  confirmedMark: { width: 53, height: 53, borderRadius: 17, backgroundColor: C.successSoft, alignItems: 'center', justifyContent: 'center' },
  confirmProviderCard: { flexDirection: 'row', alignItems: 'center', gap: 12, padding: 13, borderRadius: 14, backgroundColor: C.surfaceMuted },
  confirmProviderCopy: { flex: 1, gap: 3 },
  confirmPrice: { color: C.primary, fontSize: 16, fontWeight: '700' },
  timeline: { flexDirection: 'row', alignItems: 'flex-start', justifyContent: 'space-between', gap: 3, paddingVertical: 9 },
  timelineStep: { flex: 1, alignItems: 'center', gap: 7, position: 'relative' },
  timelineIcon: { width: 31, height: 31, borderRadius: 16, borderWidth: 1, borderColor: C.borderStrong, backgroundColor: C.surfaceMuted, alignItems: 'center', justifyContent: 'center', zIndex: 1 },
  timelineIconActive: { backgroundColor: C.primary, borderColor: C.primary },
  timelineLabel: { color: C.inkSubtle, fontSize: 8, textAlign: 'center' },
  timelineLabelActive: { color: C.primary, fontWeight: '700' },
  timelineConnector: { position: 'absolute', height: 2, backgroundColor: C.border, top: 15, left: '58%', right: '-43%' },
  timelineConnectorActive: { backgroundColor: C.primary },
  jobInfoGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  jobInfoItem: { flex: 1, minWidth: 100, backgroundColor: C.surfaceMuted, borderRadius: 11, padding: 11, gap: 5 },
  jobInfoLabel: { color: C.inkSubtle, fontSize: 9 },
  jobInfoValue: { color: C.ink, fontSize: 11, fontWeight: '700' },
  confirmationBox: { padding: 14, borderRadius: 14, backgroundColor: C.primarySoft, gap: 10 },
  confirmationText: { color: C.success, fontSize: 11, lineHeight: 16 },
  paymentPanel: { backgroundColor: C.surfaceMuted, borderRadius: 15, padding: 16, gap: 12 },
  paymentPanelTitle: { color: C.ink, fontSize: 15, fontWeight: '700' },
  paymentSummary: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingVertical: 10, borderTopWidth: 1, borderBottomWidth: 1, borderColor: C.border },
  paymentSummaryLabel: { color: C.inkSubtle, fontSize: 11 },
  paymentSummaryValue: { color: C.primary, fontSize: 17, fontWeight: '700' },
  paymentHintText: { color: C.inkMuted, fontSize: 11, lineHeight: 16 },
  successPanel: { backgroundColor: C.successSoft, padding: 15, borderRadius: 14, flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 10 },
  successText: { color: C.success, fontWeight: '700', fontSize: 12, flex: 1 },
  providerHero: { backgroundColor: C.navy, borderRadius: 24, padding: 24, minHeight: 190, flexDirection: 'row', alignItems: 'center', gap: 18 },
  providerHeroCopy: { flex: 1, gap: 10 },
  providerHeroTitle: { color: '#FFFFFF', fontSize: 30, lineHeight: 37 },
  providerHeroSubtitle: { color: C.heroSubtitle, maxWidth: 470 },
  availabilityCard: { backgroundColor: C.navySoft, borderRadius: 15, minWidth: 135, padding: 13, alignItems: 'center', gap: 7 },
  availabilityDot: { width: 8, height: 8, borderRadius: 4, backgroundColor: '#879392' },
  availabilityDotOn: { backgroundColor: '#7BD5D4' },
  availabilityLabel: { color: '#F1F5F9', fontSize: 9, fontWeight: '700', textAlign: 'center' },
  metricsGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
  metricCard: { flex: 1, minWidth: 160, backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 16, padding: 16 },
  metricIcon: { width: 36, height: 36, borderRadius: 11, alignItems: 'center', justifyContent: 'center', marginBottom: 12 },
  metricValue: { color: C.ink, fontSize: 20, fontWeight: '700', fontVariant: ['tabular-nums'] },
  metricLabel: { color: C.inkSubtle, fontSize: 10, fontWeight: '700', marginTop: 4 },
  requestCard: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 21, padding: 21, gap: 12, ...tokens.shadow.card },
  requestHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  requestPrice: { color: C.primary, fontSize: 19, fontWeight: '700' },
  requestTitle: { color: C.ink, fontSize: 18, fontWeight: '700' },
  requestDescription: { color: C.inkMuted, fontSize: 11, lineHeight: 17 },
  requestMeta: { flexDirection: 'row', gap: 18, flexWrap: 'wrap' },
  requestMetaItem: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  requestMetaText: { color: C.inkSubtle, fontSize: 10 },
  requestFooter: { borderTopWidth: 1, borderTopColor: C.border, paddingTop: 14, gap: 10 },
  requestFooterHint: { color: C.inkSubtle, fontSize: 10 },
  noticeCard: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 16, padding: 16, flexDirection: 'row', alignItems: 'flex-start', gap: 12 },
  noticeIcon: { width: 42, height: 42, borderRadius: 13, backgroundColor: C.warningSoft, alignItems: 'center', justifyContent: 'center' },
  noticeCopy: { flex: 1, gap: 7 },
  noticeTitle: { color: C.ink, fontSize: 13, fontWeight: '700' },
  noticeSubtitle: { color: C.inkSubtle, fontSize: 10, lineHeight: 15 },
  tipsCard: { backgroundColor: C.primarySoft, borderWidth: 1, borderColor: C.border, borderRadius: 15, padding: 16, flexDirection: 'row', alignItems: 'flex-start', gap: 12 },
  tipsIcon: { width: 39, height: 39, backgroundColor: C.primarySoft, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  tipsCopy: { flex: 1, gap: 5 },
  tipsTitle: { color: C.ink, fontSize: 12, fontWeight: '700' },
  tipsSubtitle: { color: C.inkMuted, fontSize: 10, lineHeight: 16 },
  adminHero: { backgroundColor: C.navy, borderRadius: 24, minHeight: 190, justifyContent: 'center', alignItems: 'flex-start', padding: 25, gap: 12 },
  adminHeroTitle: { color: '#FFFFFF', fontSize: 29, lineHeight: 35, fontWeight: '700' },
  adminHeroSubtitle: { color: C.heroSubtitle, fontSize: 12 },
  adminRow: { minHeight: 65, borderBottomWidth: 1, borderBottomColor: C.border, flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 11 },
  adminRowCopy: { flex: 1, gap: 4 },
  adminJobTitle: { color: C.ink, fontSize: 11, fontWeight: '700' },
  adminJobSub: { color: C.inkSubtle, fontSize: 9 },
  adminAmount: { color: C.primary, fontSize: 12, fontWeight: '700' },
  profileSummary: { flexDirection: 'row', alignItems: 'center', gap: 15, padding: 18, borderRadius: 16, backgroundColor: C.surfaceMuted },
  profileAvatarLarge: { width: 62, height: 62, borderRadius: 20, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  profileSummaryCopy: { flex: 1, gap: 5 },
  profileSummaryTitle: { color: C.ink, fontSize: 16, fontWeight: '700' },
  profileSummaryText: { color: C.inkSubtle, fontSize: 10 },
  profileSection: { borderWidth: 1, borderColor: C.border, borderRadius: 15, paddingHorizontal: 15 },
  profileRow: { minHeight: 70, flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 11 },
  profileRowIcon: { width: 38, height: 38, borderRadius: 12, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
  profileRowCopy: { flex: 1, gap: 4 },
  profileRowTitle: { color: C.ink, fontSize: 11, fontWeight: '700' },
  profileRowSub: { color: C.inkSubtle, fontSize: 10, lineHeight: 15 },
  profileDivider: { height: 1, backgroundColor: C.border },
  themeModePill: { paddingHorizontal: 10, paddingVertical: 6, borderRadius: 999, backgroundColor: C.primarySoft },
  themeModePillText: { color: C.primary, fontSize: 9, fontWeight: '700' },
  footer: { paddingTop: 17, borderTopWidth: 1, borderTopColor: C.border, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 12 },
  footerText: { color: C.inkSubtle, fontSize: 9 },
  demoBanner: { minHeight: 34, paddingHorizontal: 15, paddingVertical: 7, backgroundColor: C.warningSoft, borderTopWidth: 1, borderTopColor: '#F1E3C8', flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 7 },
  demoBannerText: { color: C.warning, fontSize: 9, textAlign: 'center', flexShrink: 1 },
  liveDot: { width: 6, height: 6, borderRadius: 3, backgroundColor: C.accent },
  toast: { position: 'absolute', zIndex: 20, bottom: 54, alignSelf: 'center', maxWidth: '92%', backgroundColor: C.navy, borderRadius: 13, paddingHorizontal: 16, paddingVertical: 12, flexDirection: 'row', alignItems: 'center', gap: 9, ...tokens.shadow.float },
  toastText: { color: '#FFFFFF', fontSize: 11, fontWeight: '700', flexShrink: 1, lineHeight: 16 },
  bottomNav: { minHeight: 68, paddingHorizontal: 12, paddingTop: 8, paddingBottom: 8, backgroundColor: C.surface, borderTopWidth: 1, borderTopColor: C.border, ...tokens.shadow.card, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-around' },
  bottomNavItem: { minWidth: 70, alignItems: 'center', justifyContent: 'center', gap: 4, minHeight: 45 },
  bottomNavText: { color: C.inkSubtle, fontSize: 11, fontWeight: '700' },
  bottomNavTextActive: { color: C.primary, fontWeight: '700' },
  rtl: { textAlign: 'right', writingDirection: 'rtl' },
  rtlLayout: { direction: 'rtl' },
}));
    cachedStyleTheme = key;
  }
  return cachedStyles;
}
const styles: any = new Proxy({}, { get: (_target, property) => getCachedStyles()[property as string] });

