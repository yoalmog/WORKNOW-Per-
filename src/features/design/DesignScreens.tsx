/** Screens ported from the Stitch design (Buscar Profesionales, Categorías, Perfil Profesional, Calificar Servicio). */
import React, { useState } from 'react';
import { Pressable, StyleSheet, Switch, Text, TextInput, View } from 'react-native';
import Svg, { Path, Rect, Text as SvgText } from 'react-native-svg';
import { Icon, type IconName } from '../../components/Icon';
import { tokens } from '../../theme/tokens';
import { getActivePalette } from '../../theme/theme';
import { withFonts } from '../../theme/fonts';

export type DesignPro = { id: string; name: string; trade: string; rating: number; jobs: number; distance: string; initials: string; tint: string; zone: string };
export type DesignCategory = { name: string; key: string; icon: IconName };

let C: any = getActivePalette();
let cached: any = null;
let cachedKey = '';
const styles: any = new Proxy({}, { get: (_t, p) => getStyles()[p as string] });

function BackHeader({ title, onBack, right }: { title: string; onBack: () => void; right?: React.ReactNode }) {
  return (
    <View style={styles.header}>
      <Pressable accessibilityRole="button" accessibilityLabel="Volver" onPress={onBack} style={styles.iconBtn}><View style={{ transform: [{ rotate: '180deg' }] }}><Icon name="arrow-right" size={20} color={C.ink} /></View></Pressable>
      <Text style={styles.headerTitle}>{title}</Text>
      {right ?? <View style={styles.iconBtn} />}
    </View>
  );
}

function Avatar({ pro, size = 56 }: { pro: DesignPro; size?: number }) {
  return <View style={{ width: size, height: size, borderRadius: size / 2, backgroundColor: pro.tint, alignItems: 'center', justifyContent: 'center' }}><Text style={{ color: '#181C1C', fontWeight: '700', fontSize: size * 0.3 }}>{pro.initials}</Text></View>;
}

function Rating({ pro, label }: { pro: DesignPro; label?: string }) {
  return <View style={styles.row}><Icon name="star" size={15} color={C.accent} /><Text style={styles.ratingValue}>{pro.rating.toFixed(1)}</Text><Text style={styles.muted}>({label ?? `${pro.jobs} reseñas`})</Text></View>;
}

function Available() {
  return <View style={styles.available}><View style={styles.availableDot} /><Text style={styles.availableText}>Disponible</Text></View>;
}

/* ───────── Buscar Profesionales ───────── */
export function SearchProfessionalsScreen({ pros, onBack, onOpenPro }: { pros: DesignPro[]; onBack: () => void; onOpenPro: (id: string) => void }) {
  const [view, setView] = useState<'map' | 'list'>('map');
  const [query, setQuery] = useState('');
  const [selected, setSelected] = useState(pros[1]?.id ?? pros[0]?.id);
  const filtered = pros.filter((p) => `${p.name} ${p.trade} ${p.zone}`.toLowerCase().includes(query.toLowerCase()));
  const current = pros.find((p) => p.id === selected) ?? filtered[0];
  const pins = [{ x: 0.3, y: 0.27, icon: 'zap' as IconName }, { x: 0.72, y: 0.22, icon: 'droplet' as IconName }, { x: 0.52, y: 0.52, icon: 'wrench' as IconName }];
  return (
    <View style={styles.screen}>
      <BackHeader title="Buscar Profesionales" onBack={onBack} right={<View style={styles.iconBtn}><Icon name="filter" size={20} color={C.ink} /></View>} />
      <View style={styles.searchBox}>
        <TextInput accessibilityLabel="Buscar por categoría" value={query} onChangeText={setQuery} placeholder="Buscar por categoría..." placeholderTextColor={C.inkSubtle} style={styles.searchInput} />
        <Icon name="search" size={19} color={C.primary} />
      </View>
      <View style={styles.segment}>
        {(['map', 'list'] as const).map((v) => (
          <Pressable key={v} accessibilityRole="tab" accessibilityState={{ selected: view === v }} onPress={() => setView(v)} style={[styles.segmentItem, view === v && styles.segmentActive]}>
            <Text style={[styles.segmentText, view === v && styles.segmentTextActive]}>{v === 'map' ? 'Mapa' : 'Lista'}</Text>
          </Pressable>
        ))}
      </View>
      {view === 'map' ? (
        <View style={styles.mapWrap}>
          <View style={styles.map}>
            <Svg width="100%" height="100%" viewBox="0 0 390 480" preserveAspectRatio="xMidYMid slice">
              <Rect width="390" height="480" fill="#E7F3F2" />
              <Path d="M0,180 Q70,220 95,310 T175,480 L0,480 Z" fill="#C4E6E5" />
              <Path d="M110,40 L340,120 M90,150 L360,210 M130,270 L370,320 M190,20 L150,420 M280,40 L250,440" stroke="#FFFFFF" strokeWidth={5} strokeLinecap="round" />
              <Path d="M140,85 L310,165 M160,220 L330,260 M220,70 L210,360" stroke="#D9E5E4" strokeWidth={2.5} />
              <SvgText x="155" y="135" fill="#446463" fontSize="13" fontWeight="600" fontFamily="InstrumentSans_600SemiBold">San Isidro</SvgText>
              <SvgText x="245" y="255" fill="#446463" fontSize="13" fontWeight="600" fontFamily="InstrumentSans_600SemiBold">Miraflores</SvgText>
              <SvgText x="145" y="340" fill="#446463" fontSize="12" fontWeight="500" fontFamily="InstrumentSans_500Medium">Barranco</SvgText>
            </Svg>
            {pins.map((pin, i) => {
              const pro = pros[i % pros.length];
              return (
                <Pressable key={i} accessibilityRole="button" accessibilityLabel={`Ver a ${pro.name}`} onPress={() => setSelected(pro.id)} style={[styles.pin, { left: `${pin.x * 100}%`, top: `${pin.y * 100}%` }, selected === pro.id && styles.pinActive]}>
                  <Icon name={pin.icon} size={17} color="#FFFFFF" />
                </Pressable>
              );
            })}
            <View style={styles.recenter}><Icon name="navigation" size={20} color="#FFFFFF" /></View>
          </View>
          {current ? (
            <Pressable accessibilityRole="button" onPress={() => onOpenPro(current.id)} style={styles.floatCard}>
              <Avatar pro={current} size={52} />
              <View style={{ flex: 1, minWidth: 0 }}>
                <View style={styles.spaceBetween}><Text style={styles.cardTitle}>{current.name}</Text><Text style={styles.mono}>{current.distance}</Text></View>
                <Text style={styles.muted}>{current.trade}</Text>
                <Rating pro={current} />
              </View>
              <Icon name="chevron-right" size={18} color={C.inkSubtle} />
            </Pressable>
          ) : null}
        </View>
      ) : (
        <View style={{ gap: 12 }}>
          <Text style={styles.muted}>{filtered.length} profesionales disponibles cerca de ti</Text>
          {filtered.map((pro) => (
            <Pressable key={pro.id} accessibilityRole="button" onPress={() => onOpenPro(pro.id)} style={styles.card}>
              <Avatar pro={pro} />
              <View style={{ flex: 1, minWidth: 0, gap: 3 }}>
                <View style={styles.spaceBetween}><Text style={styles.cardTitle}>{pro.name}</Text><Text style={styles.mono}>{pro.distance}</Text></View>
                <Text style={styles.muted}>{pro.trade} • {pro.zone}</Text>
                <View style={[styles.spaceBetween, { marginTop: 6 }]}><Rating pro={pro} label={String(pro.jobs)} /><Available /></View>
              </View>
            </Pressable>
          ))}
          {filtered.length === 0 ? <Text style={styles.muted}>No encontramos profesionales para esa búsqueda.</Text> : null}
        </View>
      )}
    </View>
  );
}

/* ───────── Categorías ───────── */
export function CategoriesScreen({ categories, onBack, onPick }: { categories: DesignCategory[]; onBack: () => void; onPick: (name: string) => void }) {
  return (
    <View style={styles.screen}>
      <BackHeader title="Categorías" onBack={onBack} />
      <View style={styles.grid}>
        {categories.map((cat) => (
          <Pressable key={cat.key} accessibilityRole="button" accessibilityLabel={cat.name} onPress={() => onPick(cat.name)} style={({ pressed }) => [styles.catTile, pressed && { opacity: 0.85 }]}>
            <View style={styles.catIcon}><Icon name={cat.icon} size={30} color={C.primary} /></View>
            <Text style={styles.catName}>{cat.name}</Text>
          </Pressable>
        ))}
      </View>
    </View>
  );
}

/* ───────── Perfil Profesional ───────── */
const WORKS = [{ title: 'Tablero eléctrico', zone: 'Miraflores' }, { title: 'Iluminación LED', zone: 'San Isidro' }, { title: 'Puesta a tierra', zone: 'Barranco' }, { title: 'Llaves térmicas', zone: 'San Isidro' }];
const REVIEWS = [{ name: 'Lucía Paredes', when: 'Hace 3 días', text: 'Llegó puntual a Miraflores y dejó el tablero eléctrico impecable. Muy recomendado.' }, { name: 'Jorge Salas', when: 'Hace 1 semana', text: 'Explicó todo con claridad y el precio fue el acordado. Volvería a contratarlo.' }];

export function ProfessionalProfileScreen({ pro, onBack, onRequest }: { pro: DesignPro; onBack: () => void; onRequest: () => void }) {
  const [tab, setTab] = useState<'works' | 'reviews'>('works');
  return (
    <View style={styles.screen}>
      <BackHeader title="Perfil Profesional" onBack={onBack} right={<View style={styles.iconBtn}><Icon name="external-link" size={19} color={C.ink} /></View>} />
      <View style={styles.identity}>
        <View>
          <Avatar pro={pro} size={88} />
          <View style={styles.verified}><Icon name="check" size={13} color="#FFFFFF" /></View>
        </View>
        <Text style={styles.profileName}>{pro.name}</Text>
        <Text style={styles.muted}>{pro.trade} • {pro.zone}</Text>
        <Rating pro={pro} />
        <View style={styles.metrics}>
          {[['248', 'Trabajos'], ['98%', 'Satisfacción'], ['5 años', 'Experiencia']].map(([v, l]) => (
            <View key={l} style={styles.metric}><Text style={styles.metricValue}>{v}</Text><Text style={styles.muted}>{l}</Text></View>
          ))}
        </View>
      </View>
      <View style={styles.tabs}>
        {([['works', 'Trabajos realizados'], ['reviews', `Reseñas (${pro.jobs})`]] as const).map(([k, label]) => (
          <Pressable key={k} accessibilityRole="tab" accessibilityState={{ selected: tab === k }} onPress={() => setTab(k)} style={[styles.tab, tab === k && styles.tabActive]}><Text style={[styles.tabText, tab === k && styles.tabTextActive]}>{label}</Text></Pressable>
        ))}
      </View>
      {tab === 'works' ? (
        <View style={{ gap: 16 }}>
          <View style={styles.grid}>
            {WORKS.map((w) => (
              <View key={w.title} style={styles.workTile}><View style={styles.workImage}><Icon name="zap" size={30} color={C.primary} /></View><Text style={styles.cardTitle}>{w.title}</Text><Text style={styles.muted}>{w.zone}</Text></View>
            ))}
          </View>
          <Text style={styles.sectionTitle}>Sobre mi servicio</Text>
          <Text style={styles.body}>Especialista en instalaciones eléctricas residenciales, cambio de llaves térmicas, puesta a tierra e iluminación LED. Atención puntual y garantía en cada trabajo.</Text>
        </View>
      ) : (
        <View style={{ gap: 12 }}>
          {REVIEWS.map((r) => (
            <View key={r.name} style={[styles.card, { flexDirection: 'column', alignItems: 'stretch', gap: 8 }]}>
              <View style={styles.spaceBetween}><Text style={styles.cardTitle}>{r.name}</Text><Text style={styles.muted}>{r.when}</Text></View>
              <View style={styles.row}>{[1, 2, 3, 4, 5].map((n) => <Icon key={n} name="star" size={15} color={C.accent} />)}</View>
              <Text style={styles.body}>{r.text}</Text>
            </View>
          ))}
        </View>
      )}
      <Pressable accessibilityRole="button" accessibilityLabel="Solicitar Servicio" onPress={onRequest} style={styles.cta}><Text style={styles.ctaText}>Solicitar Servicio</Text></Pressable>
    </View>
  );
}

/* ───────── Calificar Servicio ───────── */
const RATING_LABELS: Record<number, string> = { 1: '1 de 5 — Necesita mejorar', 2: '2 de 5 — Regular', 3: '3 de 5 — Aceptable', 4: '4 de 5 — Muy buen servicio', 5: '5 de 5 — Excelente trabajo' };

export function RateServiceScreen({ pro, jobTitle, amount, onBack, onDone }: { pro: DesignPro; jobTitle: string; amount: string; onBack: () => void; onDone: () => void }) {
  const [stars, setStars] = useState(5);
  const [text, setText] = useState('');
  const [sent, setSent] = useState(false);
  if (sent) {
    return (
      <View style={[styles.screen, { alignItems: 'center', gap: 14, paddingTop: 40 }]}>
        <View style={styles.successBadge}><Icon name="check" size={40} color="#FFFFFF" /></View>
        <Text style={styles.profileName}>¡Gracias por tu reseña!</Text>
        <Text style={[styles.body, { textAlign: 'center' }]}>Tu calificación de {stars} {stars === 1 ? 'estrella' : 'estrellas'} ayuda a mantener la confianza en WORKNOW Perú.</Text>
        <Pressable accessibilityRole="button" onPress={onDone} style={[styles.cta, { alignSelf: 'stretch' }]}><Text style={styles.ctaText}>Volver al inicio</Text></Pressable>
      </View>
    );
  }
  return (
    <View style={styles.screen}>
      <BackHeader title="Calificar Servicio" onBack={onBack} />
      <View style={styles.card}>
        <Avatar pro={pro} />
        <View style={{ flex: 1, minWidth: 0, gap: 3 }}>
          <View style={styles.spaceBetween}><Text style={styles.cardTitle}>{pro.name}</Text><View style={styles.available}><Text style={styles.availableText}>Completado</Text></View></View>
          <Text style={styles.muted}>{jobTitle}</Text>
          <Text style={styles.muted}>Pago en efectivo • {amount}</Text>
        </View>
      </View>
      <Text style={styles.sectionTitle}>¿Cómo fue tu experiencia?</Text>
      <View style={[styles.row, { justifyContent: 'center', gap: 8 }]}>
        {[1, 2, 3, 4, 5].map((n) => (
          <Pressable key={n} accessibilityRole="button" accessibilityLabel={`${n} estrellas`} onPress={() => setStars(n)} style={{ padding: 4 }}><Icon name="star" size={36} color={n <= stars ? C.accent : C.borderStrong} /></Pressable>
        ))}
      </View>
      <Text style={[styles.muted, { textAlign: 'center' }]}>{RATING_LABELS[stars]}</Text>
      <Text style={styles.fieldLabel}>Tu reseña</Text>
      <TextInput accessibilityLabel="Tu reseña" multiline value={text} onChangeText={setText} placeholder="Cuéntale a otros clientes cómo fue el servicio..." placeholderTextColor={C.inkSubtle} style={styles.textArea} />
      <Text style={styles.fieldLabel}>Fotos del resultado (opcional)</Text>
      <View style={styles.photoAdd}><Icon name="camera" size={22} color={C.primary} /><Text style={styles.muted}>Agregar</Text></View>
      <Pressable accessibilityRole="button" accessibilityLabel="Enviar Reseña" onPress={() => setSent(true)} style={styles.cta}><Text style={styles.ctaText}>Enviar Reseña</Text></Pressable>
    </View>
  );
}

/* ───────── Configuración ───────── */
type SettingsCopy = { title: string; profile: string; notif: string; theme: string; lang: string; langSub: string; help: string; about: string; register: string; logout: string };
const SETTINGS_COPY: Record<'es' | 'en' | 'he', SettingsCopy> = {
  es: { title: 'Configuración', profile: 'Mi Perfil', notif: 'Notificaciones', theme: 'Tema Oscuro', lang: 'Idioma de la aplicación', langSub: 'Soporte multilenguaje', help: 'Ayuda y Soporte', about: 'Acerca de WORKNOW', register: 'Registro Profesional', logout: 'Cerrar Sesión' },
  en: { title: 'Settings', profile: 'My Profile', notif: 'Notifications', theme: 'Dark Theme', lang: 'App Language', langSub: 'Multilingual support', help: 'Help & Support', about: 'About WORKNOW', register: 'Professional Sign-up', logout: 'Sign Out' },
  he: { title: 'הגדרות', profile: 'הפרופיל שלי', notif: 'התראות', theme: 'מצב כהה', lang: 'שפת האפליקציה', langSub: 'תמיכה רב־לשונית ו־RTL', help: 'עזרה ותמיכה', about: 'אודות WORKNOW', register: 'הרשמת בעל מקצוע', logout: 'התנתקות' },
};

function SettingRow({ icon, label, onPress, right }: { icon: IconName; label: string; onPress?: () => void; right?: React.ReactNode }) {
  return (
    <Pressable accessibilityRole={onPress ? 'button' : undefined} accessibilityLabel={label} disabled={!onPress} onPress={onPress} style={styles.settingRow}>
      <View style={styles.settingIcon}><Icon name={icon} size={18} color={C.primary} /></View>
      <Text style={styles.settingLabel}>{label}</Text>
      {right ?? (onPress ? <Icon name="chevron-right" size={17} color={C.inkSubtle} /> : null)}
    </Pressable>
  );
}

export function SettingsScreen({ locale, onLocale, dark, onDark, onBack, onRegister, onInfo, onLogout }: { locale: 'es' | 'en' | 'he'; onLocale: (l: 'es' | 'en' | 'he') => void; dark: boolean; onDark: (v: boolean) => void; onBack: () => void; onRegister: () => void; onInfo: (message: string) => void; onLogout: () => void }) {
  const c = SETTINGS_COPY[locale];
  const [notif, setNotif] = useState(true);
  const rtl = locale === 'he' ? { writingDirection: 'rtl' as const, textAlign: 'right' as const } : undefined;
  const track = { true: '#7BD5D4', false: C.borderStrong };
  return (
    <View style={styles.screen}>
      <BackHeader title={c.title} onBack={onBack} />
      <View style={styles.group}>
        <SettingRow icon="user" label={c.profile} onPress={() => onInfo(c.profile)} />
        <View style={styles.divider} />
        <SettingRow icon="bell" label={c.notif} right={<Switch accessibilityLabel={c.notif} value={notif} onValueChange={setNotif} trackColor={track} thumbColor={notif ? C.primary : C.surface} />} />
        <View style={styles.divider} />
        <SettingRow icon="sparkles" label={c.theme} right={<Switch accessibilityLabel={c.theme} value={dark} onValueChange={onDark} trackColor={track} thumbColor={dark ? C.primary : C.surface} />} />
        <View style={styles.divider} />
        <SettingRow icon="briefcase" label={c.register} onPress={onRegister} />
      </View>
      <View style={[styles.group, { padding: 16, gap: 12 }]}>
        <View style={styles.row}>
          <View style={styles.settingIcon}><Icon name="globe" size={18} color={C.primary} /></View>
          <View style={{ flex: 1, marginLeft: 10 }}><Text style={[styles.cardTitle, rtl]}>{c.lang}</Text><Text style={[styles.muted, rtl]}>{c.langSub}</Text></View>
        </View>
        <View style={{ flexDirection: 'row', gap: 8 }}>
          {([['es', 'Español'], ['en', 'English'], ['he', 'עברית (RTL)']] as const).map(([code, label]) => (
            <Pressable key={code} accessibilityRole="button" accessibilityState={{ selected: locale === code }} onPress={() => onLocale(code)} style={[styles.langBtn, locale === code && styles.langBtnActive]}><Text style={[styles.langText, locale === code && styles.langTextActive]}>{label}</Text></Pressable>
          ))}
        </View>
      </View>
      <View style={styles.group}>
        <SettingRow icon="help" label={c.help} onPress={() => onInfo(c.help)} />
        <View style={styles.divider} />
        <SettingRow icon="info" label={c.about} onPress={() => onInfo('WORKNOW Perú')} />
      </View>
      <Pressable accessibilityRole="button" accessibilityLabel={c.logout} onPress={onLogout} style={styles.logout}><Text style={styles.ctaText}>{c.logout}</Text></Pressable>
    </View>
  );
}

/* ───────── Registro Profesional ───────── */
export function ProRegistrationScreen({ categories, onBack, onDone }: { categories: DesignCategory[]; onBack: () => void; onDone: () => void }) {
  const [step, setStep] = useState(0);
  const [name, setName] = useState('');
  const [zone, setZone] = useState('');
  const [specialty, setSpecialty] = useState('');
  const [picked, setPicked] = useState<string[]>([]);
  const [about, setAbout] = useState('');
  const steps = ['Datos', 'Categorías', 'Perfil'];
  const canNext = step === 0 ? name.trim().length > 1 && specialty !== '' : step === 1 ? picked.length > 0 : true;
  const toggle = (n: string) => setPicked((cur) => (cur.includes(n) ? cur.filter((x) => x !== n) : [...cur, n]));
  return (
    <View style={styles.screen}>
      <BackHeader title="Registro Profesional" onBack={() => (step === 0 ? onBack() : setStep(step - 1))} />
      <View style={styles.stepper}>
        {steps.map((label, i) => (
          <View key={label} style={styles.stepItem}>
            <View style={[styles.stepDot, i <= step && styles.stepDotOn]}>{i < step ? <Icon name="check" size={14} color="#FFFFFF" /> : <Text style={[styles.stepNum, i <= step && { color: '#FFFFFF' }]}>{i + 1}</Text>}</View>
            <Text style={[styles.muted, i === step && { color: C.primary, fontWeight: '600' }]}>{label}</Text>
          </View>
        ))}
      </View>
      {step === 0 ? (
        <View style={{ gap: 12 }}>
          <View style={{ alignItems: 'center', gap: 8 }}><View style={styles.regAvatar}><Icon name="user" size={36} color={C.primary} /></View><Text style={styles.sectionTitle}>Completa tu perfil profesional</Text></View>
          <Text style={styles.fieldLabel}>Nombre completo</Text>
          <TextInput accessibilityLabel="Nombre completo" value={name} onChangeText={setName} placeholder="Juan Pérez" placeholderTextColor={C.inkSubtle} style={styles.input} />
          <Text style={styles.fieldLabel}>Zona de servicio</Text>
          <TextInput accessibilityLabel="Zona de servicio" value={zone} onChangeText={setZone} placeholder="Miraflores, Lima" placeholderTextColor={C.inkSubtle} style={styles.input} />
          <Text style={styles.fieldLabel}>Especialidad</Text>
          <View style={styles.chips}>{categories.map((cat) => <Pressable key={cat.key} accessibilityRole="button" accessibilityState={{ selected: specialty === cat.name }} onPress={() => setSpecialty(cat.name)} style={[styles.chip, specialty === cat.name && styles.chipOn]}><Text style={[styles.chipText, specialty === cat.name && styles.chipTextOn]}>{cat.name}</Text></Pressable>)}</View>
        </View>
      ) : step === 1 ? (
        <View style={{ gap: 12 }}>
          <Text style={styles.sectionTitle}>¿Qué servicios ofreces?</Text>
          <View style={styles.grid}>
            {categories.map((cat) => (
              <Pressable key={cat.key} accessibilityRole="button" accessibilityState={{ selected: picked.includes(cat.name) }} onPress={() => toggle(cat.name)} style={[styles.catTile, { minHeight: 104 }, picked.includes(cat.name) && { borderColor: C.primary, backgroundColor: C.primarySoft }]}>
                <Icon name={cat.icon} size={26} color={C.primary} /><Text style={styles.catName}>{cat.name}</Text>
              </Pressable>
            ))}
          </View>
        </View>
      ) : (
        <View style={{ gap: 12 }}>
          <Text style={styles.sectionTitle}>Cuéntanos sobre tu servicio</Text>
          <TextInput accessibilityLabel="Sobre mi servicio" multiline value={about} onChangeText={setAbout} placeholder="Años de experiencia, garantía, horarios..." placeholderTextColor={C.inkSubtle} style={styles.textArea} />
          <View style={[styles.card, { alignItems: 'center' }]}><Icon name="shield-check" size={20} color={C.primary} /><Text style={[styles.body, { flex: 1 }]}>Verificaremos tu DNI y antecedentes antes de activar tu perfil.</Text></View>
        </View>
      )}
      <Pressable accessibilityRole="button" accessibilityState={{ disabled: !canNext }} disabled={!canNext} onPress={() => (step < 2 ? setStep(step + 1) : onDone())} style={[styles.cta, !canNext && { opacity: 0.45 }]}><Text style={styles.ctaText}>{step < 2 ? 'Continuar' : 'Enviar solicitud'}</Text></Pressable>
    </View>
  );
}

/* ───────── Panel de Administración ───────── */
const ADMIN_STATS = [{ label: 'Profesionales Activos', value: '412', note: '+18 esta semana' }, { label: 'Solicitudes Pendientes', value: '6', note: 'Revisión de DNI y antecedentes' }, { label: 'Trabajos Completados', value: '1,284', note: 'Promedio 4.8 ★' }, { label: 'Disputas Abiertas', value: '2', note: 'Requieren seguimiento' }];
const ADMIN_REQUESTS = [{ id: 'r1', name: 'Juan Pérez', trade: 'Electricista', zone: 'Surco, Lima', docs: 'DNI + Antecedentes', ready: true }, { id: 'r2', name: 'María Rojas', trade: 'Pintora Residencial', zone: 'Miraflores, Lima', docs: 'DNI pendiente', ready: false }, { id: 'r3', name: 'Luis Quispe', trade: 'Carpintero', zone: 'San Borja, Lima', docs: 'DNI + Antecedentes', ready: true }];
const ADMIN_DISPUTES = [{ id: '#DSP-104', title: 'Trabajo incompleto en cocina', meta: 'Cliente: R. Salazar • Plomería' }, { id: '#DSP-103', title: 'Revisión de reseña reportada', meta: 'Profesional: C. Mendoza • Electricidad' }];

export function AdminPanelScreen({ onNotify }: { onNotify: (message: string) => void }) {
  const [approved, setApproved] = useState<string[]>([]);
  return (
    <View style={styles.screen}>
      <Text style={styles.profileName}>Resumen Operativo</Text>
      <View style={styles.grid}>
        {ADMIN_STATS.map((st) => (
          <View key={st.label} style={styles.statCard}><Text style={styles.muted}>{st.label}</Text><Text style={styles.statValue}>{st.value}</Text><Text style={[styles.muted, { color: C.primary }]}>{st.note}</Text></View>
        ))}
      </View>
      <View style={styles.group}>
        <View style={{ padding: 16, gap: 4 }}><Text style={styles.sectionTitle}>Solicitudes de Ingreso y Documentos</Text><Text style={styles.muted}>Verifica identidad y área de servicio antes de activar el perfil</Text></View>
        {ADMIN_REQUESTS.map((r) => {
          const done = approved.includes(r.id);
          return (
            <View key={r.id} style={styles.tableRow}>
              <View style={{ flex: 1, minWidth: 0, gap: 3 }}>
                <Text style={styles.cardTitle}>{r.name}</Text>
                <Text style={styles.muted}>{r.trade} · {r.zone}</Text>
                <View style={[styles.available, !r.ready && { backgroundColor: C.warningSoft }, { alignSelf: 'flex-start' }]}><Text style={[styles.availableText, !r.ready && { color: C.warning }]}>{r.docs}</Text></View>
              </View>
              <Pressable accessibilityRole="button" disabled={done} onPress={() => { if (r.ready) { setApproved((cur) => [...cur, r.id]); onNotify(`${r.name} aprobado`); } else onNotify('Faltan documentos por revisar'); }} style={[styles.smallBtn, done && { backgroundColor: C.successSoft }]}><Text style={[styles.smallBtnText, done && { color: C.success }]}>{done ? 'Aprobado' : r.ready ? 'Aprobar' : 'Revisar'}</Text></Pressable>
            </View>
          );
        })}
      </View>
      <View style={styles.group}>
        <View style={[styles.spaceBetween, { padding: 16 }]}><Text style={styles.sectionTitle}>Disputas y Reportes de Reseñas</Text><View style={[styles.available, { backgroundColor: C.dangerSoft }]}><Text style={[styles.availableText, { color: C.danger }]}>2 activas</Text></View></View>
        {ADMIN_DISPUTES.map((d) => (
          <View key={d.id} style={styles.tableRow}>
            <View style={{ flex: 1, minWidth: 0, gap: 3 }}><Text style={styles.mono}>{d.id}</Text><Text style={styles.cardTitle}>{d.title}</Text><Text style={styles.muted}>{d.meta}</Text></View>
            <Pressable accessibilityRole="button" onPress={() => onNotify(`Gestionando ${d.id}`)} style={styles.smallBtn}><Text style={styles.smallBtnText}>Gestionar</Text></Pressable>
          </View>
        ))}
      </View>
    </View>
  );
}

function getStyles() {
  const palette = getActivePalette();
  const key = palette.canvas;
  if (!cached || cachedKey !== key) {
    C = palette;
    cached = StyleSheet.create(withFonts({
      screen: { gap: 16 },
      header: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
      headerTitle: { flex: 1, color: C.ink, fontSize: 20, fontWeight: '700' },
      iconBtn: { width: 40, height: 40, borderRadius: 20, alignItems: 'center', justifyContent: 'center' },
      row: { flexDirection: 'row', alignItems: 'center', gap: 4 },
      spaceBetween: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 },
      muted: { color: C.inkMuted, fontSize: 12 },
      body: { color: C.ink, fontSize: 14, lineHeight: 21 },
      mono: { color: C.inkMuted, fontSize: 12, fontVariant: ['tabular-nums'] },
      ratingValue: { color: C.ink, fontSize: 12, fontWeight: '600', fontVariant: ['tabular-nums'] },
      cardTitle: { color: C.ink, fontSize: 16, fontWeight: '600', flexShrink: 1 },
      sectionTitle: { color: C.ink, fontSize: 18, fontWeight: '600' },
      fieldLabel: { color: C.ink, fontSize: 14, fontWeight: '600' },
      card: { backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, padding: 16, flexDirection: 'row', alignItems: 'flex-start', gap: 14, ...tokens.shadow.card },
      available: { flexDirection: 'row', alignItems: 'center', gap: 6, paddingHorizontal: 10, paddingVertical: 5, borderRadius: 9999, backgroundColor: C.successSoft },
      availableDot: { width: 6, height: 6, borderRadius: 3, backgroundColor: C.success },
      availableText: { color: C.success, fontSize: 11, fontWeight: '600' },
      searchBox: { height: 48, paddingHorizontal: 18, borderRadius: 9999, borderWidth: 1, borderColor: C.border, backgroundColor: C.surface, flexDirection: 'row', alignItems: 'center', gap: 10 },
      searchInput: { flex: 1, color: C.ink, fontSize: 14, minWidth: 0 },
      segment: { flexDirection: 'row', gap: 8 },
      segmentItem: { flex: 1, height: 40, borderRadius: 9999, backgroundColor: C.surfaceMuted, alignItems: 'center', justifyContent: 'center' },
      segmentActive: { backgroundColor: C.primary },
      segmentText: { color: C.inkMuted, fontSize: 14, fontWeight: '600' },
      segmentTextActive: { color: '#FFFFFF' },
      mapWrap: { gap: 12 },
      map: { height: 420, borderRadius: 16, overflow: 'hidden', backgroundColor: '#E7F3F2' },
      pin: { position: 'absolute', width: 36, height: 36, marginLeft: -18, marginTop: -18, borderRadius: 18, backgroundColor: C.primary, alignItems: 'center', justifyContent: 'center', borderWidth: 2, borderColor: '#FFFFFF' },
      pinActive: { backgroundColor: '#0D7C7B', transform: [{ scale: 1.15 }] },
      recenter: { position: 'absolute', right: 14, bottom: 14, width: 46, height: 46, borderRadius: 23, backgroundColor: C.primary, alignItems: 'center', justifyContent: 'center', ...tokens.shadow.float },
      floatCard: { backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, padding: 14, flexDirection: 'row', alignItems: 'center', gap: 12, ...tokens.shadow.float },
      grid: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
      catTile: { flexGrow: 1, flexBasis: '45%', minHeight: 130, backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, alignItems: 'center', justifyContent: 'center', gap: 12, padding: 16, ...tokens.shadow.card },
      catIcon: { width: 56, height: 56, borderRadius: 16, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
      catName: { color: C.ink, fontSize: 14, fontWeight: '600' },
      identity: { alignItems: 'center', gap: 6, backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 24, padding: 20, ...tokens.shadow.card },
      verified: { position: 'absolute', right: 0, bottom: 0, width: 26, height: 26, borderRadius: 13, backgroundColor: C.success, alignItems: 'center', justifyContent: 'center', borderWidth: 2, borderColor: '#FFFFFF' },
      profileName: { color: C.ink, fontSize: 24, fontWeight: '700' },
      metrics: { flexDirection: 'row', alignSelf: 'stretch', marginTop: 10, backgroundColor: C.surfaceMuted, borderRadius: 16, paddingVertical: 12 },
      metric: { flex: 1, alignItems: 'center', gap: 2 },
      metricValue: { color: C.primary, fontSize: 18, fontWeight: '700', fontVariant: ['tabular-nums'] },
      tabs: { flexDirection: 'row', gap: 24, borderBottomWidth: 1, borderBottomColor: C.border },
      tab: { paddingBottom: 12, borderBottomWidth: 2, borderBottomColor: 'transparent' },
      tabActive: { borderBottomColor: C.primary },
      tabText: { color: C.inkMuted, fontSize: 14, fontWeight: '600' },
      tabTextActive: { color: C.primary },
      workTile: { flexGrow: 1, flexBasis: '45%', gap: 3 },
      workImage: { height: 110, borderRadius: 16, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center', marginBottom: 4 },
      cta: { minHeight: 52, borderRadius: 9999, backgroundColor: C.primary, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 20 },
      ctaText: { color: '#FFFFFF', fontSize: 16, fontWeight: '600' },
      textArea: { minHeight: 110, borderWidth: 1, borderColor: C.borderStrong, borderRadius: 12, backgroundColor: C.surface, padding: 14, color: C.ink, fontSize: 14, textAlignVertical: 'top' },
      photoAdd: { width: 96, height: 96, borderRadius: 16, borderWidth: 1, borderStyle: 'dashed', borderColor: C.borderStrong, alignItems: 'center', justifyContent: 'center', gap: 4 },
      group: { backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, overflow: 'hidden', ...tokens.shadow.card },
      divider: { height: 1, backgroundColor: C.border, marginLeft: 62 },
      settingRow: { minHeight: 60, paddingHorizontal: 16, flexDirection: 'row', alignItems: 'center', gap: 12 },
      settingIcon: { width: 38, height: 38, borderRadius: 19, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
      settingLabel: { flex: 1, color: C.ink, fontSize: 15, fontWeight: '500' },
      langBtn: { flex: 1, minHeight: 42, borderRadius: 12, backgroundColor: C.surfaceMuted, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 6 },
      langBtnActive: { backgroundColor: C.primary },
      langText: { color: C.ink, fontSize: 12, fontWeight: '600' },
      langTextActive: { color: '#FFFFFF' },
      logout: { minHeight: 52, borderRadius: 9999, backgroundColor: '#BA1A1A', alignItems: 'center', justifyContent: 'center' },
      stepper: { flexDirection: 'row', justifyContent: 'space-between', paddingHorizontal: 8 },
      stepItem: { alignItems: 'center', gap: 6, flex: 1 },
      stepDot: { width: 28, height: 28, borderRadius: 14, backgroundColor: C.surfaceMuted, borderWidth: 1, borderColor: C.borderStrong, alignItems: 'center', justifyContent: 'center' },
      stepDotOn: { backgroundColor: C.success, borderColor: C.success },
      stepNum: { color: C.inkMuted, fontSize: 12, fontWeight: '600' },
      regAvatar: { width: 84, height: 84, borderRadius: 42, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
      input: { minHeight: 50, borderWidth: 1, borderColor: C.borderStrong, borderRadius: 12, backgroundColor: C.surface, paddingHorizontal: 14, color: C.ink, fontSize: 14 },
      chips: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
      chip: { paddingHorizontal: 14, minHeight: 38, borderRadius: 9999, backgroundColor: C.surfaceMuted, borderWidth: 1, borderColor: C.border, alignItems: 'center', justifyContent: 'center' },
      chipOn: { backgroundColor: C.primary, borderColor: C.primary },
      chipText: { color: C.ink, fontSize: 13, fontWeight: '500' },
      chipTextOn: { color: '#FFFFFF' },
      statCard: { flexGrow: 1, flexBasis: '45%', backgroundColor: C.surface, borderRadius: 16, borderWidth: 1, borderColor: C.border, padding: 16, gap: 4, ...tokens.shadow.card },
      statValue: { color: C.ink, fontSize: 28, fontWeight: '700', fontVariant: ['tabular-nums'] },
      tableRow: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingHorizontal: 16, paddingVertical: 14, borderTopWidth: 1, borderTopColor: C.border },
      smallBtn: { minHeight: 38, paddingHorizontal: 16, borderRadius: 9999, backgroundColor: C.primarySoft, alignItems: 'center', justifyContent: 'center' },
      smallBtnText: { color: C.primary, fontSize: 13, fontWeight: '600' },
      successBadge: { width: 96, height: 96, borderRadius: 48, backgroundColor: C.success, alignItems: 'center', justifyContent: 'center' },
    }));
    cachedKey = key;
  }
  return cached;
}
