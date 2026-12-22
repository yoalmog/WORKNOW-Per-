import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import type { SupabaseClient } from '@supabase/supabase-js';
import { tokens } from '../../theme/tokens';
import { getActivePalette } from '../../theme/theme';
import { withFonts } from '../../theme/fonts';

type Application = { id: string; provider_id: string; headline: string; bio: string; status: string; requested_categories: string[]; created_at: string };
type Provider = { user_id: string; display_name: string; headline: string | null; approval_state: string; accepting_jobs: boolean; rating: number; completed_jobs: number };
type Job = { id: string; title: string; city: string; status: string; offered_price: number; created_at: string };
type Payment = { id: string; method: string; status: string; gross_amount: number; platform_fee: number; created_at: string };
type Dispute = { id: string; booking_id: string; reason: string; description: string | null; status: string; created_at: string };

let C: any = getActivePalette();
const money = (n: number) => `S/ ${Number(n || 0).toFixed(2)}`;

export function AdminDashboard({ client, locale, onRefresh }: { client: SupabaseClient; locale: 'es' | 'en' | 'he'; onRefresh: () => Promise<void> }) {
  const he = locale === 'he';
  const [busy, setBusy] = useState(true);
  const [workingId, setWorkingId] = useState('');
  const [error, setError] = useState('');
  const [applications, setApplications] = useState<Application[]>([]);
  const [providers, setProviders] = useState<Provider[]>([]);
  const [jobs, setJobs] = useState<Job[]>([]);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [disputes, setDisputes] = useState<Dispute[]>([]);

  const load = useCallback(async () => {
    setBusy(true); setError('');
    try {
      const [apps, providerRows, jobRows, paymentRows, disputeRows] = await Promise.all([
        client.from('provider_applications').select('id,provider_id,headline,bio,status,requested_categories,created_at').order('created_at', { ascending: false }).limit(50),
        client.from('provider_profiles').select('user_id,display_name,headline,approval_state,accepting_jobs,rating,completed_jobs').order('created_at', { ascending: false }).limit(100),
        client.from('jobs').select('id,title,city,status,offered_price,created_at').order('created_at', { ascending: false }).limit(50),
        client.from('payments').select('id,method,status,gross_amount,platform_fee,created_at').order('created_at', { ascending: false }).limit(50),
        client.from('disputes').select('id,booking_id,reason,description,status,created_at').order('created_at', { ascending: false }).limit(50),
      ]);
      if (apps.error) throw apps.error;
      if (providerRows.error) throw providerRows.error;
      if (jobRows.error) throw jobRows.error;
      if (paymentRows.error) throw paymentRows.error;
      if (disputeRows.error) throw disputeRows.error;
      const appRows = (apps.data ?? []) as Application[];
      setApplications(appRows);
      setProviders((providerRows.data ?? []) as Provider[]);
      setJobs((jobRows.data ?? []) as Job[]);
      setPayments((paymentRows.data ?? []) as Payment[]);
      setDisputes((disputeRows.data ?? []) as Dispute[]);
    } catch (e) { setError(e instanceof Error ? e.message : 'Could not load admin data.'); }
    finally { setBusy(false); }
  }, [client]);

  useEffect(() => { void load(); }, [load]);

  const review = async (id: string, approve: boolean) => {
    setWorkingId(id); setError('');
    try {
      const { error: rpcError } = await client.rpc('review_provider_application', { p_application_id: id, p_approve: approve });
      if (rpcError) throw rpcError;
      await load(); await onRefresh();
    } catch (e) { setError(e instanceof Error ? e.message : 'Review failed.'); }
    finally { setWorkingId(''); }
  };

  const setState = async (id: string, state: 'verified' | 'suspended' | 'rejected' | 'pending') => {
    setWorkingId(id); setError('');
    try {
      const { error: rpcError } = await client.rpc('set_provider_approval_state', { p_provider_id: id, p_state: state });
      if (rpcError) throw rpcError;
      await load(); await onRefresh();
    } catch (e) { setError(e instanceof Error ? e.message : 'Provider update failed.'); }
    finally { setWorkingId(''); }
  };

  const updateDispute = async (id: string, status: 'investigating' | 'resolved' | 'rejected') => {
    setWorkingId(id); setError('');
    try {
      const { error: updateError } = await client.from('disputes').update({
        status,
        resolution: status === 'investigating' ? 'Under review by WORKNOW support' : status === 'resolved' ? 'Resolved by WORKNOW support' : 'Rejected by WORKNOW support',
        resolved_at: status === 'investigating' ? null : new Date().toISOString(),
      }).eq('id', id);
      if (updateError) throw updateError;
      await load(); await onRefresh();
    } catch (e) { setError(e instanceof Error ? e.message : 'Dispute update failed.'); }
    finally { setWorkingId(''); }
  };

  const pending = applications.filter(a => a.status === 'pending');
  const activeJobs = jobs.filter(j => !['completed', 'cancelled', 'expired'].includes(j.status));
  const pendingPayments = payments.filter(p => ['pending', 'created', 'cash_reported'].includes(p.status));
  const feeTotal = payments.reduce((sum, p) => sum + Number(p.platform_fee || 0), 0);
  const title = he ? 'מרכז ניהול' : locale === 'en' ? 'Admin dashboard' : 'Panel de administración';
  const subtitle = he ? 'ניהול בעלי מקצוע, עבודות ותשלומים' : locale === 'en' ? 'Manage professionals, jobs and payments' : 'Gestiona profesionales, trabajos y pagos';
  const statusLabel = (s: string) => ({ verified: he ? 'מאומת' : 'Verificado', pending: he ? 'ממתין' : 'Pendiente', rejected: he ? 'נדחה' : 'Rechazado', suspended: he ? 'מושהה' : 'Suspendido', published: 'Publicado', searching: 'Buscando', candidate_pending: 'Por aprobar', confirmed: 'Confirmado', in_progress: 'En curso', completed: 'Completado', open: he ? 'פתוח' : locale === 'en' ? 'Open' : 'Abierto', investigating: he ? 'בבדיקה' : locale === 'en' ? 'Investigating' : 'En revisión', resolved: he ? 'טופל' : locale === 'en' ? 'Resolved' : 'Resuelto', cash_reported: 'Efectivo reportado', cash_confirmed: 'Cash confirmed', created: he ? 'נוצר' : locale === 'en' ? 'Created' : 'Creado', approved: he ? 'אושר' : locale === 'en' ? 'Approved' : 'Aprobado', refunded: he ? 'הוחזר' : locale === 'en' ? 'Refunded' : 'Reembolsado', charged_back: he ? 'הכחשת עסקה' : locale === 'en' ? 'Chargeback' : 'Contracargo' }[s] ?? s);
  const actionLabel = (s: string) => he ? ({ verified: 'מאומת', suspended: 'השהיה', rejected: 'דחייה', pending: 'החזרה לבדיקה' }[s] ?? s) : ({ verified: 'Verificar', suspended: 'Suspender', rejected: 'Rechazar', pending: 'Volver a revisión' }[s] ?? s);

  return <View style={s.stack}>
    <View style={s.heading}><View style={{ flex: 1, gap: 4 }}><Text style={s.eyebrow}>CHAMBA PERÚ · WORKNOW</Text><Text style={[s.title, he && s.rtl]}>{title}</Text><Text style={[s.muted, he && s.rtl]}>{subtitle}</Text></View><Pressable onPress={() => void load()} style={s.refresh}><Text style={s.refreshText}>{he ? 'רענון' : locale === 'en' ? 'Refresh' : 'Actualizar'}</Text></Pressable></View>
    {error ? <Text style={s.error}>{error}</Text> : null}
    <View style={s.stats}>
      <Stat label={he ? 'בקשות לאישור' : 'Solicitudes pendientes'} value={pending.length} />
      <Stat label={he ? 'בעלי מקצוע' : 'Profesionales'} value={providers.length} />
      <Stat label={he ? 'עבודות פעילות' : 'Trabajos activos'} value={activeJobs.length} />
      <Stat label={he ? 'תשלומים לבדיקה' : 'Pagos por revisar'} value={pendingPayments.length} />
    </View>
    <View style={s.card}>
      <Text style={s.section}>{he ? 'בקשות הצטרפות לאישור' : 'Solicitudes profesionales'}</Text>
      {busy ? <ActivityIndicator color={C.primary} /> : pending.length === 0 ? <Text style={s.muted}>{he ? 'אין בקשות שממתינות לאישור.' : 'No hay solicitudes pendientes.'}</Text> : pending.map(a => {
        return <View key={a.id} style={s.item}><View style={s.itemTop}><View style={{ flex: 1, gap: 3 }}><Text style={s.name}>{a.headline || `Profesional ${a.provider_id.slice(0, 8)}`}</Text><Text style={s.muted}>ID: {a.provider_id.slice(0, 8)} · Perú</Text></View><Text style={s.tag}>{statusLabel(a.status)}</Text></View><Text style={s.body}>{a.bio}</Text><View style={s.actions}><Action label={he ? 'אישור' : 'Aprobar'} disabled={!!workingId} onPress={() => void review(a.id, true)} /><Action secondary label={he ? 'דחייה' : 'Rechazar'} disabled={!!workingId} onPress={() => void review(a.id, false)} /></View></View>;
      })}
    </View>
    <View style={s.card}>
      <Text style={s.section}>{he ? 'אימות וניהול בעלי מקצוע' : 'Verificación de profesionales'}</Text>
      {providers.map(p => <View key={p.user_id} style={s.item}><View style={s.itemTop}><View style={{ flex: 1, gap: 3 }}><Text style={s.name}>{p.display_name || `Profesional ${p.user_id.slice(0, 8)}`}</Text><Text style={s.muted}>{p.headline || '—'} · ★ {Number(p.rating || 0).toFixed(1)} · {p.completed_jobs} trabajos</Text></View><Text style={s.tag}>{statusLabel(p.approval_state)}</Text></View><View style={s.actions}>{p.approval_state !== 'verified' ? <Action label={actionLabel('verified')} disabled={!!workingId} onPress={() => void setState(p.user_id, 'verified')} /> : null}{p.approval_state !== 'suspended' ? <Action secondary label={actionLabel('suspended')} disabled={!!workingId} onPress={() => void setState(p.user_id, 'suspended')} /> : <Action secondary label={actionLabel('pending')} disabled={!!workingId} onPress={() => void setState(p.user_id, 'pending')} />}</View></View>)}
      {!busy && providers.length === 0 ? <Text style={s.muted}>—</Text> : null}
    </View>
    <View style={s.card}><Text style={s.section}>{he ? 'עבודות אחרונות' : 'Trabajos recientes'}</Text>{jobs.slice(0, 12).map(j => <View key={j.id} style={s.row}><View style={{ flex: 1, gap: 3 }}><Text style={s.name}>{j.title}</Text><Text style={s.muted}>{j.city} · {statusLabel(j.status)}</Text></View><Text style={s.amount}>{money(j.offered_price)}</Text></View>)}</View>
    <View style={s.card}>
      <Text style={s.section}>{he ? 'מחלוקות ודיווחים' : locale === 'en' ? 'Disputes and reports' : 'Disputas y reportes'}</Text>
      {disputes.length === 0 ? <Text style={s.muted}>{he ? 'אין דיווחים פתוחים.' : 'No hay reportes registrados.'}</Text> : disputes.map(d => <View key={d.id} style={s.item}>
        <View style={s.itemTop}><View style={{ flex: 1, gap: 3 }}><Text style={s.name}>{d.reason} · {d.booking_id.slice(0, 8)}</Text><Text style={s.muted}>{d.description || '—'}</Text></View><Text style={s.tag}>{statusLabel(d.status)}</Text></View>
        {d.status !== 'resolved' && d.status !== 'rejected' ? <View style={s.actions}>
          {d.status === 'open' ? <Action label={he ? 'בדיקה' : 'Investigar'} disabled={!!workingId} onPress={() => void updateDispute(d.id, 'investigating')} /> : null}
          <Action label={he ? 'סגור כטופל' : 'Resolver'} disabled={!!workingId} onPress={() => void updateDispute(d.id, 'resolved')} />
          <Action secondary label={he ? 'דחייה' : 'Rechazar'} disabled={!!workingId} onPress={() => void updateDispute(d.id, 'rejected')} />
        </View> : null}
      </View>)}
    </View>
    <View style={s.card}><Text style={s.section}>{he ? 'תשלומים ועמלות' : 'Pagos y comisiones'}</Text><View style={s.itemTop}><Text style={s.muted}>{he ? 'עמלות ברשומות האחרונות' : 'Comisiones registradas (últimos 50)'}</Text><Text style={s.amount}>{money(feeTotal)}</Text></View>{payments.slice(0, 12).map(p => <View key={p.id} style={s.row}><View style={{ flex: 1, gap: 3 }}><Text style={s.name}>{p.method.toUpperCase()} · {statusLabel(p.status)}</Text><Text style={s.muted}>{new Date(p.created_at).toLocaleDateString()}</Text></View><Text style={s.amount}>{money(p.gross_amount)}</Text></View>)}<Text style={s.note}>{he ? 'הפאנל מציג סטטוס ורישומים בלבד. אין כאן חיוב או העברת כספים.' : 'Este panel solo muestra registros y estados. No procesa cobros ni transferencias.'}</Text></View>
    <Text style={s.footer}>{he ? 'הגישה מוגבלת לפי הרשאת admin במסד הנתונים.' : 'Acceso protegido por el rol admin y las políticas RLS de Supabase.'}</Text>
  </View>;
}

function Stat({ label, value }: { label: string; value: number }) { return <View style={s.stat}><Text style={s.statValue}>{value}</Text><Text style={s.statLabel}>{label}</Text></View>; }
function Action({ label, onPress, disabled, secondary = false }: { label: string; onPress: () => void; disabled: boolean; secondary?: boolean }) { return <Pressable disabled={disabled} onPress={onPress} style={[s.action, secondary && s.actionSecondary, disabled && { opacity: 0.5 }]}><Text style={[s.actionText, secondary && s.actionTextSecondary]}>{label}</Text></Pressable>; }

let cachedStyles: any;
let cachedStyleTheme = '';
function getCachedStyles() {
  const palette = getActivePalette();
  const key = palette.canvas;
  if (!cachedStyles || cachedStyleTheme !== key) {
    C = palette;
    cachedStyles = StyleSheet.create(withFonts({
  stack: { gap: 14 }, heading: { flexDirection: 'row', alignItems: 'center', gap: 10 }, eyebrow: { color: C.primary, fontSize: 10, fontWeight: '700', letterSpacing: 1 }, title: { color: C.ink, fontSize: 23, fontWeight: '700' }, rtl: { textAlign: 'right', writingDirection: 'rtl' }, muted: { color: C.inkMuted, fontSize: 11, lineHeight: 16 }, refresh: { borderWidth: 1, borderColor: C.border, borderRadius: 9, paddingHorizontal: 12, paddingVertical: 9 }, refreshText: { color: C.primary, fontSize: 11, fontWeight: '600' }, error: { color: C.danger, backgroundColor: C.dangerSoft, padding: 10, borderRadius: 9, fontSize: 11 },
  stats: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 }, stat: { flexGrow: 1, flexBasis: '46%', backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 13, padding: 13, gap: 5, ...tokens.shadow.card }, statValue: { color: C.primary, fontSize: 22, fontWeight: '700' }, statLabel: { color: C.inkMuted, fontSize: 10, fontWeight: '700' }, card: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 15, padding: 15, gap: 12, ...tokens.shadow.card }, section: { color: C.ink, fontSize: 15, fontWeight: '700' }, item: { borderTopWidth: 1, borderTopColor: C.border, paddingTop: 12, gap: 9 }, itemTop: { flexDirection: 'row', alignItems: 'center', gap: 8 }, name: { color: C.ink, fontSize: 12, fontWeight: '700' }, tag: { color: C.primary, backgroundColor: C.primarySoft, paddingHorizontal: 8, paddingVertical: 5, borderRadius: 7, fontSize: 9, fontWeight: '600' }, body: { color: C.inkMuted, fontSize: 11, lineHeight: 17 }, actions: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 }, action: { backgroundColor: C.primary, borderRadius: 9, minHeight: 38, paddingHorizontal: 12, alignItems: 'center', justifyContent: 'center' }, actionSecondary: { backgroundColor: C.surfaceMuted, borderWidth: 1, borderColor: C.border }, actionText: { color: '#FFFFFF', fontSize: 10, fontWeight: '700' }, actionTextSecondary: { color: C.primary }, row: { flexDirection: 'row', alignItems: 'center', gap: 12, borderTopWidth: 1, borderTopColor: C.border, paddingTop: 10 }, amount: { color: C.primary, fontSize: 12, fontWeight: '700' }, note: { color: C.warning, fontSize: 10, lineHeight: 15, backgroundColor: C.warningSoft, padding: 10, borderRadius: 9 }, footer: { color: C.inkSubtle, fontSize: 10, textAlign: 'center', paddingVertical: 6 },
}));
    cachedStyleTheme = key;
  }
  return cachedStyles;
}
const s: any = new Proxy({}, { get: (_target, property) => getCachedStyles()[property as string] });

