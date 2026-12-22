import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import type { SupabaseClient } from '@supabase/supabase-js';
import { tokens } from '../../theme/tokens';
import { getActivePalette } from '../../theme/theme';
import { withFonts } from '../../theme/fonts';

type Booking = { id: string; job_id: string; customer_id: string; provider_id: string; status: string };
type Dispute = { id: string; booking_id: string; reason: string; description: string | null; status: string; created_at: string };
type Props = { client: SupabaseClient; bookings: Booking[]; userId: string; locale: 'es' | 'en' | 'he'; onSubmitted?: () => void };

let C: any = getActivePalette();
export function BookingDisputes({ client, bookings, userId, locale, onSubmitted }: Props) {
  const he = locale === 'he';
  const [selected, setSelected] = useState(bookings[0]?.id ?? '');
  const [reason, setReason] = useState('quality');
  const [description, setDescription] = useState('');
  const [rows, setRows] = useState<Dispute[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const copy = he
    ? { title: 'דיווח על בעיה בעבודה', intro: 'אפשר לפתוח מחלוקת רק לגבי הזמנה קיימת. הצוות יבדוק את הדיווח.', booking: 'בחר הזמנה', reason: 'סיבת הדיווח', description: 'תיאור נוסף (לא חובה)', send: 'שלח דיווח', empty: 'אין הזמנות שניתן לדווח עליהן.', history: 'הדיווחים שלי', none: 'עדיין לא שלחת דיווחים.', success: 'הדיווח נשלח לצוות התמיכה.', failed: 'לא ניתן לשלוח את הדיווח.', quality: 'איכות העבודה', payment: 'תשלום או מחיר', conduct: 'התנהגות או בטיחות', noShow: 'בעל המקצוע לא הגיע', status: { open: 'פתוח', investigating: 'בבדיקה', resolved: 'טופל', rejected: 'נדחה' } }
    : locale === 'en'
      ? { title: 'Report a job issue', intro: 'You can open a dispute for an existing booking. Our support team will review it.', booking: 'Choose booking', reason: 'Reason', description: 'Additional details (optional)', send: 'Submit report', empty: 'No bookings are available for reporting.', history: 'My reports', none: 'You have not submitted reports yet.', success: 'Your report was sent to support.', failed: 'Could not submit the report.', quality: 'Work quality', payment: 'Payment or price', conduct: 'Conduct or safety', noShow: 'Professional did not arrive', status: { open: 'Open', investigating: 'Under review', resolved: 'Resolved', rejected: 'Rejected' } }
      : { title: 'Reportar un problema', intro: 'Puedes abrir una disputa sobre una reserva existente. El equipo de soporte revisará el caso.', booking: 'Seleccionar reserva', reason: 'Motivo', description: 'Detalles adicionales (opcional)', send: 'Enviar reporte', empty: 'No hay reservas disponibles para reportar.', history: 'Mis reportes', none: 'Todavía no has enviado reportes.', success: 'Tu reporte fue enviado a soporte.', failed: 'No se pudo enviar el reporte.', quality: 'Calidad del trabajo', payment: 'Pago o precio', conduct: 'Conducta o seguridad', noShow: 'El profesional no llegó', status: { open: 'Abierto', investigating: 'En revisión', resolved: 'Resuelto', rejected: 'Rechazado' } };

  const load = useCallback(async () => {
    const { data, error: queryError } = await client.from('disputes')
      .select('id,booking_id,reason,description,status,created_at')
      .eq('opened_by', userId).order('created_at', { ascending: false }).limit(30);
    if (!queryError) setRows((data ?? []) as Dispute[]);
  }, [client, userId]);
  useEffect(() => { void load(); }, [load]);

  const submit = async () => {
    if (!selected) return;
    setBusy(true); setError(''); setNotice('');
    try {
      const { error: insertError } = await client.from('disputes').insert({
        booking_id: selected,
        opened_by: userId,
        reason,
        description: description.trim() || null,
        status: 'open',
      });
      if (insertError) throw insertError;
      setDescription('');
      setNotice(copy.success);
      await load();
      onSubmitted?.();
    } catch (e) { setError(e instanceof Error ? e.message : copy.failed); }
    finally { setBusy(false); }
  };

  const reasonOptions = [
    ['quality', copy.quality], ['payment', copy.payment], ['conduct', copy.conduct], ['no_show', copy.noShow],
  ] as const;

  return <View style={s.stack}>
    <View style={s.card}>
      <Text style={s.title}>{copy.title}</Text>
      <Text style={s.muted}>{copy.intro}</Text>
      {bookings.length === 0 ? <Text style={s.empty}>{copy.empty}</Text> : <>
        <Text style={s.label}>{copy.booking}</Text>
        <View style={s.options}>{bookings.map((b) => <Pressable key={b.id} onPress={() => setSelected(b.id)} style={[s.option, selected === b.id && s.optionActive]}><Text style={[s.optionText, selected === b.id && s.optionTextActive]}>{b.id.slice(0, 8)} · {b.status}</Text></Pressable>)}</View>
        <Text style={s.label}>{copy.reason}</Text>
        <View style={s.options}>{reasonOptions.map(([value, label]) => <Pressable key={value} onPress={() => setReason(value)} style={[s.option, reason === value && s.optionActive]}><Text style={[s.optionText, reason === value && s.optionTextActive]}>{label}</Text></Pressable>)}</View>
        <Text style={s.label}>{copy.description}</Text>
        <TextInput value={description} onChangeText={setDescription} multiline maxLength={2000} placeholder={copy.description} placeholderTextColor={C.inkSubtle} style={[s.input, he && s.rtl]} />
        <Pressable disabled={busy || !selected} onPress={() => void submit()} style={[s.button, (busy || !selected) && s.disabled]}><Text style={s.buttonText}>{busy ? '…' : copy.send}</Text></Pressable>
      </>}
      {error ? <Text style={s.error}>{error}</Text> : null}
      {notice ? <Text style={s.success}>{notice}</Text> : null}
    </View>
    <View style={s.card}>
      <Text style={s.section}>{copy.history}</Text>
      {rows.length === 0 ? <Text style={s.muted}>{copy.none}</Text> : rows.map((r) => <View key={r.id} style={s.historyRow}>
        <View style={{ flex: 1, gap: 3 }}><Text style={s.optionText}>{reasonOptions.find(([key]) => key === r.reason)?.[1] ?? r.reason}</Text><Text style={s.muted}>{r.booking_id.slice(0, 8)} · {new Date(r.created_at).toLocaleDateString()}</Text></View>
        <Text style={s.status}>{copy.status[r.status as keyof typeof copy.status] ?? r.status}</Text>
      </View>)}
    </View>
  </View>;
}
let cachedStyles: any;
let cachedStyleTheme = '';
function getCachedStyles() {
  const palette = getActivePalette();
  const key = palette.canvas;
  if (!cachedStyles || cachedStyleTheme !== key) {
    C = palette;
    cachedStyles = StyleSheet.create(withFonts({
  stack: { gap: 12 }, card: { backgroundColor: C.surface, borderColor: C.border, borderWidth: 1, borderRadius: 15, padding: 14, gap: 10 },
  title: { color: C.ink, fontSize: 17, fontWeight: '700' }, section: { color: C.ink, fontSize: 14, fontWeight: '700' }, muted: { color: C.inkMuted, fontSize: 11, lineHeight: 17 },
  empty: { color: C.inkMuted, fontSize: 12, paddingVertical: 10 }, label: { color: C.ink, fontSize: 11, fontWeight: '600' },
  options: { flexDirection: 'row', flexWrap: 'wrap', gap: 7 }, option: { borderWidth: 1, borderColor: C.border, borderRadius: 9, paddingHorizontal: 10, paddingVertical: 8 }, optionActive: { backgroundColor: C.primarySoft, borderColor: C.primary },
  optionText: { color: C.ink, fontSize: 10, fontWeight: '700' }, optionTextActive: { color: C.primary, fontWeight: '700' }, input: { minHeight: 80, borderWidth: 1, borderColor: C.borderStrong, borderRadius: 10, padding: 10, color: C.ink, textAlignVertical: 'top', fontSize: 12 }, rtl: { textAlign: 'right', writingDirection: 'rtl' },
  button: { backgroundColor: C.primary, borderRadius: 10, minHeight: 44, alignItems: 'center', justifyContent: 'center' }, buttonText: { color: '#fff', fontSize: 12, fontWeight: '700' }, disabled: { opacity: 0.5 },
  error: { color: C.danger, fontSize: 11 }, success: { color: C.success, fontSize: 11, fontWeight: '700' }, historyRow: { borderTopWidth: 1, borderTopColor: C.border, paddingTop: 10, flexDirection: 'row', alignItems: 'center', gap: 10 }, status: { color: C.primary, fontSize: 10, fontWeight: '700' },
}));
    cachedStyleTheme = key;
  }
  return cachedStyles;
}
const s: any = new Proxy({}, { get: (_target, property) => getCachedStyles()[property as string] });

