import React, { useMemo, useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  SafeAreaView,
  ScrollView,
  StatusBar,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { Icon } from '../../components/Icon';
import { signInWithEmail, signUpWithEmail, type AuthLocale } from '../../lib/services/auth';
import { hasAuthValidationErrors, validateAuthInput } from '../../domain/authValidation';
import { tokens } from '../../theme/tokens';
import { getActivePalette, getActiveTheme } from '../../theme/theme';
import { withFonts } from '../../theme/fonts';

let C: any = getActivePalette();
type AuthMode = 'sign_in' | 'sign_up';

const COPY: Record<AuthLocale, Record<string, string>> = {
  es: {
    eyebrow: 'WORKNOW PERÚ', title: 'Tu cuenta, tus trabajos.', subtitle: 'Accede para publicar solicitudes o gestionar tu actividad profesional.',
    signIn: 'Iniciar sesión', signUp: 'Crear cuenta', fullName: 'Nombre completo', email: 'Correo electrónico', password: 'Contraseña',
    fullNameHint: 'Tu nombre', emailHint: 'nombre@ejemplo.com', passwordHint: 'Al menos 8 caracteres', submitIn: 'Entrar', submitUp: 'Crear mi cuenta',
    switchIn: '¿Ya tienes cuenta? Inicia sesión', switchUp: '¿Aún no tienes cuenta? Regístrate',
    emailRequired: 'Introduce un correo válido.', passwordRequired: 'La contraseña debe tener al menos 8 caracteres.', nameRequired: 'Introduce tu nombre completo.',
    emailSent: 'Cuenta creada. Revisa tu correo para confirmar la dirección antes de iniciar sesión.',
    secure: 'Tu cuenta está protegida por Supabase Auth.', authError: 'No se pudo completar la solicitud.',
    checking: 'Comprobando tu sesión…', connected: 'Sesión iniciada', connectedText: 'La autenticación y la base de datos ya están conectadas. La interfaz de trabajos reales todavía está en integración; por ahora puedes explorar la demostración local.',
    next: 'Siguiente etapa: conectar trabajos, perfiles profesionales y actualizaciones en tiempo real.', signOut: 'Cerrar sesión',
  },
  en: {
    eyebrow: 'WORKNOW PERÚ', title: 'Your account. Your work.', subtitle: 'Sign in to post requests or manage your professional activity.',
    signIn: 'Sign in', signUp: 'Create account', fullName: 'Full name', email: 'Email address', password: 'Password',
    fullNameHint: 'Your name', emailHint: 'name@example.com', passwordHint: 'At least 8 characters', submitIn: 'Continue', submitUp: 'Create account',
    switchIn: 'Already have an account? Sign in', switchUp: 'New to WORKNOW? Create an account',
    emailRequired: 'Enter a valid email address.', passwordRequired: 'Password must contain at least 8 characters.', nameRequired: 'Enter your full name.',
    emailSent: 'Account created. Check your email to confirm your address before signing in.',
    secure: 'Your account is protected by Supabase Auth.', authError: 'The request could not be completed.',
    checking: 'Checking your session…', connected: 'Signed in', connectedText: 'Authentication and the database are connected. Live job screens are still being integrated; for now, you can explore the local demonstration.',
    next: 'Next stage: connect jobs, professional profiles and real-time updates.', signOut: 'Sign out',
  },
  he: {
    eyebrow: 'WORKNOW פרו', title: 'החשבון שלך. העבודות שלך.', subtitle: 'התחבר כדי לפרסם עבודות או לנהל את הפעילות המקצועית שלך.',
    signIn: 'כניסה', signUp: 'יצירת חשבון', fullName: 'שם מלא', email: 'כתובת דוא״ל', password: 'סיסמה',
    fullNameHint: 'השם שלך', emailHint: 'name@example.com', passwordHint: 'לפחות 8 תווים', submitIn: 'התחברות', submitUp: 'יצירת חשבון',
    switchIn: 'כבר יש לך חשבון? כניסה', switchUp: 'חדש ב־WORKNOW? יצירת חשבון',
    emailRequired: 'יש להזין כתובת דוא״ל תקינה.', passwordRequired: 'הסיסמה חייבת להכיל לפחות 8 תווים.', nameRequired: 'יש להזין שם מלא.',
    emailSent: 'החשבון נוצר. יש לבדוק את הדוא״ל ולאשר את הכתובת לפני הכניסה.',
    secure: 'החשבון מוגן באמצעות Supabase Auth.', authError: 'לא ניתן להשלים את הבקשה.',
    checking: 'בודק את ההתחברות…', connected: 'התחברת בהצלחה', connectedText: 'מערכת ההתחברות ומסד הנתונים כבר מחוברים. מסכי העבודות האמיתיים עדיין בתהליך שילוב; בינתיים אפשר להציג את ההדגמה המקומית.',
    next: 'השלב הבא: חיבור עבודות, פרופילים מקצועיים ועדכונים בזמן אמת.', signOut: 'התנתקות',
  },
};

export function AuthScreen({ locale, onLocaleChange }: { locale: AuthLocale; onLocaleChange: (locale: AuthLocale) => void }) {
  const copy = COPY[locale];
  const rtl = locale === 'he';
  const [mode, setMode] = useState<AuthMode>('sign_in');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const validation = useMemo(() => validateAuthInput({ email, password, fullName, mode }), [email, password, fullName, mode]);

  const submit = async () => {
    setError('');
    setNotice('');
    if (hasAuthValidationErrors(validation)) {
      setError(validation.fullName ? copy.nameRequired : validation.email ? copy.emailRequired : copy.passwordRequired);
      return;
    }
    setBusy(true);
    try {
      if (mode === 'sign_in') {
        await signInWithEmail(email, password);
      } else {
        const result = await signUpWithEmail({ email, password, fullName, locale });
        if (result.requiresEmailConfirmation) setNotice(copy.emailSent);
      }
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : copy.authError);
    } finally {
      setBusy(false);
    }
  };

  return (
    <SafeAreaView style={styles.safe}>
      <StatusBar barStyle={getActiveTheme() === 'dark' ? 'light-content' : 'dark-content'} />
      <KeyboardAvoidingView style={styles.keyboard} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
        <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
          <View style={[styles.shell, rtl && styles.rtl]}>
            <View style={styles.brandHeader}>
              <View style={styles.brandRow}>
                <View style={styles.brandMark}><Text style={styles.brandMarkText}>W</Text></View>
                <View><Text style={styles.brandName}>WORKNOW</Text><Text style={styles.brandTag}>{copy.eyebrow}</Text></View>
              </View>
              <View style={styles.localeSwitch}>
                {(['es', 'en', 'he'] as AuthLocale[]).map((item) => (
                  <Pressable key={item} accessibilityRole="button" accessibilityState={{ selected: locale === item }} onPress={() => onLocaleChange(item)} style={[styles.localeOption, locale === item && styles.localeOptionActive]}>
                    <Text style={[styles.localeText, locale === item && styles.localeTextActive]}>{item.toUpperCase()}</Text>
                  </Pressable>
                ))}
              </View>
            </View>
            <View style={styles.card}>
              <View style={styles.headerIcon}><Icon name="shield-check" size={24} color={C.primary} /></View>
              <Text style={[styles.title, rtl && styles.textRtl]}>{copy.title}</Text>
              <Text style={[styles.subtitle, rtl && styles.textRtl]}>{copy.subtitle}</Text>
              <View style={styles.tabs}>
                <Pressable accessibilityRole="tab" accessibilityState={{ selected: mode === 'sign_in' }} onPress={() => { setMode('sign_in'); setError(''); setNotice(''); }} style={[styles.tab, mode === 'sign_in' && styles.tabActive]}>
                  <Text style={[styles.tabText, mode === 'sign_in' && styles.tabTextActive]}>{copy.signIn}</Text>
                </Pressable>
                <Pressable accessibilityRole="tab" accessibilityState={{ selected: mode === 'sign_up' }} onPress={() => { setMode('sign_up'); setError(''); setNotice(''); }} style={[styles.tab, mode === 'sign_up' && styles.tabActive]}>
                  <Text style={[styles.tabText, mode === 'sign_up' && styles.tabTextActive]}>{copy.signUp}</Text>
                </Pressable>
              </View>
              {mode === 'sign_up' ? <Field label={copy.fullName} value={fullName} onChangeText={(v) => { setFullName(v); setError(''); }} placeholder={copy.fullNameHint} rtl={rtl} /> : null}
              <Field label={copy.email} value={email} onChangeText={(v) => { setEmail(v); setError(''); }} placeholder={copy.emailHint} keyboardType="email-address" autoCapitalize="none" rtl={rtl} />
              <View style={styles.field}>
                <Text style={[styles.label, rtl && styles.textRtl]}>{copy.password}</Text>
                <View style={styles.passwordWrap}>
                  <TextInput
                    accessibilityLabel={copy.password}
                    value={password}
                    onChangeText={(v) => { setPassword(v); setError(''); }}
                    placeholder={copy.passwordHint}
                    placeholderTextColor={C.inkSubtle}
                    secureTextEntry={!showPassword}
                    autoCapitalize="none"
                    textContentType={mode === 'sign_up' ? 'newPassword' : 'password'}
                    style={[styles.input, styles.passwordInput, rtl && styles.textRtl]}
                  />
                  <Pressable accessibilityRole="button" accessibilityLabel={showPassword ? 'Hide password' : 'Show password'} onPress={() => setShowPassword((v) => !v)} style={styles.eyeButton}>
                    <Icon name={showPassword ? 'eye-off' : 'eye'} size={18} color={C.inkMuted} />
                  </Pressable>
                </View>
              </View>
              {error ? <View accessibilityRole="alert" style={styles.error}><Icon name="alert-circle" size={16} color={C.danger} /><Text style={styles.errorText}>{error}</Text></View> : null}
              {notice ? <View style={styles.notice}><Icon name="mail-check" size={16} color={C.success} /><Text style={styles.noticeText}>{notice}</Text></View> : null}
              <Pressable accessibilityRole="button" disabled={busy} onPress={submit} style={({ pressed }) => [styles.submit, busy && styles.disabled, pressed && !busy && styles.pressed]}>
                {busy ? <ActivityIndicator color="#FFFFFF" /> : <Text style={styles.submitText}>{mode === 'sign_in' ? copy.submitIn : copy.submitUp}</Text>}
                {!busy ? <Icon name="arrow-right" color="#FFFFFF" size={18} /> : null}
              </Pressable>
              <Pressable accessibilityRole="button" onPress={() => { setMode((m) => m === 'sign_in' ? 'sign_up' : 'sign_in'); setError(''); setNotice(''); }} style={styles.switchMode}>
                <Text style={styles.switchText}>{mode === 'sign_in' ? copy.switchUp : copy.switchIn}</Text>
              </Pressable>
            </View>
            <View style={styles.secureLine}><Icon name="lock" size={14} color={C.inkSubtle} /><Text style={styles.secureText}>{copy.secure}</Text></View>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

export function AuthenticatedSessionScreen({ email, locale, onLocaleChange, onSignOut }: { email: string; locale: AuthLocale; onLocaleChange: (locale: AuthLocale) => void; onSignOut: () => void }) {
  const copy = COPY[locale];
  const rtl = locale === 'he';
  return (
    <SafeAreaView style={styles.safe}>
      <StatusBar barStyle={getActiveTheme() === 'dark' ? 'light-content' : 'dark-content'} />
      <View style={[styles.sessionShell, rtl && styles.rtl]}>
        <View style={styles.brandHeader}>
          <View style={styles.brandRow}>
            <View style={styles.brandMark}><Text style={styles.brandMarkText}>W</Text></View>
            <View><Text style={styles.brandName}>WORKNOW</Text><Text style={styles.brandTag}>{copy.eyebrow}</Text></View>
          </View>
          <View style={styles.localeSwitch}>
            {(['es', 'en', 'he'] as AuthLocale[]).map((item) => (
              <Pressable key={item} accessibilityRole="button" accessibilityState={{ selected: locale === item }} onPress={() => onLocaleChange(item)} style={[styles.localeOption, locale === item && styles.localeOptionActive]}>
                <Text style={[styles.localeText, locale === item && styles.localeTextActive]}>{item.toUpperCase()}</Text>
              </Pressable>
            ))}
          </View>
        </View>
        <View style={styles.sessionCard}>
          <View style={styles.sessionIcon}><Icon name="check-circle" size={30} color={C.success} /></View>
          <Text style={[styles.title, rtl && styles.textRtl]}>{copy.connected}</Text>
          <Text style={[styles.subtitle, rtl && styles.textRtl]}>{copy.connectedText}</Text>
          <View style={styles.emailCard}><Icon name="user" size={18} color={C.primary} /><Text style={styles.emailText}>{email}</Text></View>
          <View style={styles.notice}><Icon name="info" size={16} color={C.info} /><Text style={styles.noticeText}>{copy.next}</Text></View>
          <Pressable accessibilityRole="button" onPress={onSignOut} style={styles.signOut}>
            <Icon name="log-out" size={17} color={C.danger} /><Text style={styles.signOutText}>{copy.signOut}</Text>
          </Pressable>
        </View>
      </View>
    </SafeAreaView>
  );
}

function Field({ label, value, onChangeText, placeholder, rtl, keyboardType, autoCapitalize }: {
  label: string; value: string; onChangeText: (value: string) => void; placeholder: string; rtl: boolean;
  keyboardType?: 'default' | 'email-address'; autoCapitalize?: 'none' | 'sentences' | 'words' | 'characters';
}) {
  return (
    <View style={styles.field}>
      <Text style={[styles.label, rtl && styles.textRtl]}>{label}</Text>
      <TextInput accessibilityLabel={label} value={value} onChangeText={onChangeText} placeholder={placeholder} placeholderTextColor={C.inkSubtle} keyboardType={keyboardType} autoCapitalize={autoCapitalize} autoCorrect={false} style={[styles.input, rtl && styles.textRtl]} />
    </View>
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
  keyboard: { flex: 1 },
  scroll: { minHeight: '100%', justifyContent: 'center', padding: 22 },
  shell: { width: '100%', maxWidth: 470, alignSelf: 'center', gap: 22 },
  sessionShell: { flex: 1, width: '100%', maxWidth: 540, alignSelf: 'center', justifyContent: 'center', padding: 22, gap: 22 },
  rtl: { direction: 'rtl' },
  textRtl: { textAlign: 'right', writingDirection: 'rtl' },
  brandHeader: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', gap: 12 },
  brandRow: { flexDirection: 'row', alignItems: 'center', gap: 11, alignSelf: 'flex-start' },
  localeSwitch: { flexDirection: 'row', gap: 4, padding: 3, borderRadius: 10, backgroundColor: C.surfaceMuted },
  localeOption: { minWidth: 31, minHeight: 29, paddingHorizontal: 6, borderRadius: 7, alignItems: 'center', justifyContent: 'center' },
  localeOptionActive: { backgroundColor: C.surface, ...tokens.shadow.card },
  localeText: { color: C.inkSubtle, fontSize: 9, fontWeight: '700' },
  localeTextActive: { color: C.primary },
  brandMark: { width: 42, height: 42, borderRadius: 13, backgroundColor: C.primary, justifyContent: 'center', alignItems: 'center' },
  brandMarkText: { color: '#FFFFFF', fontSize: 22, fontWeight: '700' },
  brandName: { color: C.ink, fontWeight: '700', fontSize: 17, letterSpacing: 1.4 },
  brandTag: { color: C.inkSubtle, fontWeight: '600', fontSize: 9, letterSpacing: 1.1, marginTop: 2 },
  card: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 26, padding: 25, gap: 17, ...tokens.shadow.card },
  headerIcon: { width: 48, height: 48, borderRadius: 15, alignItems: 'center', justifyContent: 'center', backgroundColor: C.primarySoft },
  title: { color: C.ink, fontSize: 28, fontWeight: '700', letterSpacing: -0.6 },
  subtitle: { color: C.inkMuted, fontSize: 13, lineHeight: 20, marginTop: -8 },
  tabs: { flexDirection: 'row', padding: 4, borderRadius: 12, backgroundColor: C.surfaceMuted, gap: 5 },
  tab: { flex: 1, alignItems: 'center', justifyContent: 'center', minHeight: 41, borderRadius: 9 },
  tabActive: { backgroundColor: C.surface, ...tokens.shadow.card },
  tabText: { color: C.inkMuted, fontSize: 12, fontWeight: '600' },
  tabTextActive: { color: C.primary },
  field: { gap: 7 },
  label: { color: C.ink, fontSize: 11, fontWeight: '600' },
  input: { minHeight: 49, borderWidth: 1, borderColor: C.borderStrong, borderRadius: 14, paddingHorizontal: 14, color: C.ink, backgroundColor: C.surface, fontSize: 13 },
  passwordWrap: { position: 'relative', justifyContent: 'center' },
  passwordInput: { paddingEnd: 47 },
  eyeButton: { position: 'absolute', right: 5, width: 40, height: 40, alignItems: 'center', justifyContent: 'center' },
  error: { backgroundColor: C.dangerSoft, borderRadius: 10, padding: 11, flexDirection: 'row', gap: 8, alignItems: 'center' },
  errorText: { color: C.danger, flex: 1, fontSize: 11, lineHeight: 16 },
  notice: { backgroundColor: C.successSoft, borderRadius: 10, padding: 11, flexDirection: 'row', gap: 8, alignItems: 'center' },
  noticeText: { color: C.ink, flex: 1, fontSize: 11, lineHeight: 17 },
  submit: { backgroundColor: C.primary, minHeight: 51, borderRadius: 15, paddingHorizontal: 18, alignItems: 'center', justifyContent: 'center', flexDirection: 'row', gap: 10, marginTop: 2 },
  submitText: { color: '#FFFFFF', fontSize: 13, fontWeight: '700' },
  disabled: { opacity: 0.65 },
  pressed: { opacity: 0.85, transform: [{ scale: 0.99 }] },
  switchMode: { minHeight: 38, alignItems: 'center', justifyContent: 'center' },
  switchText: { color: C.primary, fontSize: 11, fontWeight: '600', textAlign: 'center' },
  secureLine: { alignSelf: 'center', flexDirection: 'row', alignItems: 'center', gap: 7 },
  secureText: { color: C.inkSubtle, fontSize: 10 },
  sessionCard: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 26, padding: 26, gap: 18, ...tokens.shadow.card },
  sessionIcon: { width: 58, height: 58, borderRadius: 18, backgroundColor: C.successSoft, alignItems: 'center', justifyContent: 'center' },
  emailCard: { backgroundColor: C.surfaceMuted, borderRadius: 12, padding: 13, flexDirection: 'row', alignItems: 'center', gap: 10 },
  emailText: { color: C.ink, fontSize: 12, fontWeight: '700', flex: 1 },
  signOut: { borderWidth: 1, borderColor: C.border, minHeight: 46, borderRadius: 11, alignItems: 'center', justifyContent: 'center', flexDirection: 'row', gap: 8 },
  signOutText: { color: C.danger, fontSize: 12, fontWeight: '600' },
}));
    cachedStyleTheme = key;
  }
  return cachedStyles;
}
const styles: any = new Proxy({}, { get: (_target, property) => getCachedStyles()[property as string] });

