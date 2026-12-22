import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { tokens } from '../../theme/tokens';
import { getActivePalette } from '../../theme/theme';
import { withFonts } from '../../theme/fonts';
import { sendBookingNotification } from '../../lib/services/notifications';

type Booking = { id: string; job_id: string; customer_id: string; provider_id: string; status: string };
type Message = { id: string; booking_id: string; sender_id: string; body: string; created_at: string };
type Locale = 'es' | 'en' | 'he';

let C: any = getActivePalette();
const COPY = {
  es: { title: 'Mensajes', intro: 'Habla de forma privada con la otra persona de tu reserva.', empty: 'Todavía no tienes reservas confirmadas para chatear.', choose: 'Selecciona una conversación', job: 'Trabajo', placeholder: 'Escribe un mensaje…', send: 'Enviar', loading: 'Cargando mensajes…', none: 'Aún no hay mensajes. ¡Inicia la conversación!', error: 'No se pudieron cargar los mensajes.', retry: 'Reintentar', you: 'Tú', other: 'Participante', sending: 'Enviando…' },
  en: { title: 'Messages', intro: 'Chat privately with the other person in your booking.', empty: 'You do not have confirmed bookings to chat about yet.', choose: 'Choose a conversation', job: 'Job', placeholder: 'Write a message…', send: 'Send', loading: 'Loading messages…', none: 'No messages yet. Start the conversation!', error: 'Messages could not be loaded.', retry: 'Retry', you: 'You', other: 'Participant', sending: 'Sending…' },
  he: { title: 'הודעות', intro: 'שיחה פרטית עם הצד השני בהזמנה שלך.', empty: 'עדיין אין לך הזמנות מאושרות שאפשר לשוחח לגביהן.', choose: 'בחר שיחה', job: 'עבודה', placeholder: 'כתוב הודעה…', send: 'שליחה', loading: 'טוען הודעות…', none: 'אין הודעות עדיין. אפשר להתחיל בשיחה!', error: 'לא ניתן לטעון את ההודעות.', retry: 'נסה שוב', you: 'אתה', other: 'משתתף', sending: 'שולח…' },
} satisfies Record<Locale, Record<string, string>>;

export function BookingChat({ client, bookings, userId, locale }: {
  client: any; bookings: Booking[]; userId: string; locale: Locale;
}) {
  const copy = COPY[locale];
  const rtl = locale === 'he';
  const [selectedId, setSelectedId] = useState('');
  const [messages, setMessages] = useState<Message[]>([]);
  const [draft, setDraft] = useState('');
  const [loading, setLoading] = useState(false);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const selected = useMemo(() => bookings.find((booking) => booking.id === selectedId) ?? null, [bookings, selectedId]);

  const loadMessages = useCallback(async () => {
    if (!selectedId) { setMessages([]); return; }
    setLoading(true);
    setError('');
    const result = await client.from('messages')
      .select('id,booking_id,sender_id,body,created_at')
      .eq('booking_id', selectedId)
      .order('created_at', { ascending: true })
      .limit(200);
    if (result.error) setError(result.error.message || copy.error);
    else setMessages((result.data ?? []) as Message[]);
    setLoading(false);
  }, [client, selectedId, copy.error]);

  useEffect(() => { void loadMessages(); }, [loadMessages]);

  useEffect(() => {
    if (!selectedId) return;
    const channel = client.channel(`worknow-chat-${selectedId}`)
      .on('postgres_changes', { event: 'INSERT', schema: 'public', table: 'messages', filter: `booking_id=eq.${selectedId}` }, (payload: { new: Message }) => {
        const incoming = payload.new;
        setMessages((current) => current.some((item) => item.id === incoming.id) ? current : [...current, incoming]);
      })
      .subscribe();
    return () => { void client.removeChannel(channel); };
  }, [client, selectedId]);

  const sendMessage = async () => {
    const body = draft.trim();
    if (!selected || !body || sending) return;
    setSending(true);
    setError('');
    const result = await client.from('messages').insert({ booking_id: selected.id, sender_id: userId, body }).select('id,booking_id,sender_id,body,created_at').single();
    if (result.error) setError(result.error.message || copy.error);
    else {
      const sent = result.data as Message;
      setMessages((current) => current.some((item) => item.id === sent.id) ? current : [...current, sent]);
      setDraft('');
      const notificationTitle = locale === 'he' ? 'הודעה חדשה ב-WORKNOW' : locale === 'en' ? 'New WORKNOW message' : 'Nuevo mensaje en WORKNOW';
      const notificationBody = body.length > 140 ? `${body.slice(0, 137)}…` : body;
      void sendBookingNotification({ bookingId: selected.id, title: notificationTitle, body: notificationBody, kind: 'message', messageId: sent.id }).catch((caught) => {
        console.info('WORKNOW push notification was not delivered.', caught instanceof Error ? caught.message : '');
      });
    }
    setSending(false);
  };

  return (
    <View style={styles.container}>
      <View style={styles.heading}>
        <Text style={[styles.title, rtl && styles.rtl]}>{copy.title}</Text>
        <Text style={[styles.intro, rtl && styles.rtl]}>{copy.intro}</Text>
      </View>
      {!bookings.length ? <View style={styles.empty}><Text style={styles.emptyText}>{copy.empty}</Text></View> : (
        <>
          <Text style={[styles.sectionLabel, rtl && styles.rtl]}>{copy.choose}</Text>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.bookingList}>
            {bookings.map((booking) => (
              <Pressable key={booking.id} onPress={() => setSelectedId(booking.id)} style={[styles.bookingChip, selectedId === booking.id && styles.bookingChipActive]}>
                <Text style={[styles.bookingText, selectedId === booking.id && styles.bookingTextActive]}>{copy.job} · {booking.job_id.slice(0, 8)}</Text>
                <Text style={[styles.bookingStatus, selectedId === booking.id && styles.bookingTextActive]}>{booking.status}</Text>
              </Pressable>
            ))}
          </ScrollView>
          {selected ? (
            <View style={styles.chatCard}>
              <View style={styles.chatHeader}><Text style={styles.chatTitle}>{copy.job} · {selected.job_id.slice(0, 8)}</Text><Text style={styles.chatStatus}>{selected.status}</Text></View>
              {error ? <View style={styles.errorRow}><Text style={styles.errorText}>{error}</Text><Pressable onPress={() => void loadMessages()}><Text style={styles.retry}>{copy.retry}</Text></Pressable></View> : null}
              <ScrollView style={styles.messageArea} contentContainerStyle={styles.messageContent}>
                {loading ? <ActivityIndicator color={C.primary} /> : messages.length === 0 ? <Text style={styles.emptyText}>{copy.none}</Text> : messages.map((message) => {
                  const mine = message.sender_id === userId;
                  return <View key={message.id} style={[styles.messageBubble, mine ? styles.myMessage : styles.theirMessage, rtl && (mine ? styles.myMessageRtl : styles.theirMessageRtl)]}>
                    <Text style={[styles.messageAuthor, mine && styles.myMessageAuthor]}>{mine ? copy.you : copy.other}</Text>
                    <Text style={[styles.messageBody, mine && styles.myMessageBody]}>{message.body}</Text>
                    <Text style={[styles.messageTime, mine && styles.myMessageTime]}>{new Date(message.created_at).toLocaleTimeString(locale === 'he' ? 'he-IL' : locale === 'es' ? 'es-PE' : 'en-US', { hour: '2-digit', minute: '2-digit' })}</Text>
                  </View>;
                })}
              </ScrollView>
              <View style={styles.composer}>
                <TextInput value={draft} onChangeText={setDraft} placeholder={copy.placeholder} placeholderTextColor={C.inkSubtle} multiline maxLength={4000} style={[styles.input, rtl && styles.rtl]} />
                <Pressable accessibilityRole="button" disabled={!draft.trim() || sending} onPress={() => void sendMessage()} style={[styles.sendButton, (!draft.trim() || sending) && styles.disabled]}>
                  <Text style={styles.sendText}>{sending ? copy.sending : copy.send}</Text>
                </Pressable>
              </View>
            </View>
          ) : null}
        </>
      )}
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
  container: { gap: 14 }, heading: { gap: 5 }, title: { color: C.ink, fontSize: 21, fontWeight: '700' }, intro: { color: C.inkMuted, fontSize: 12, lineHeight: 18 }, rtl: { textAlign: 'right', writingDirection: 'rtl' },
  empty: { padding: 22, borderRadius: 14, backgroundColor: C.surface, borderWidth: 1, borderColor: C.border }, emptyText: { color: C.inkMuted, fontSize: 12, textAlign: 'center', lineHeight: 19 },
  sectionLabel: { color: C.ink, fontSize: 12, fontWeight: '600' }, bookingList: { gap: 8 }, bookingChip: { minWidth: 150, padding: 11, borderRadius: 12, borderWidth: 1, borderColor: C.border, backgroundColor: C.surface, gap: 4 }, bookingChipActive: { borderColor: C.primary, backgroundColor: C.primary }, bookingText: { color: C.ink, fontSize: 11, fontWeight: '600' }, bookingTextActive: { color: '#FFFFFF' }, bookingStatus: { color: C.inkSubtle, fontSize: 10 },
  chatCard: { backgroundColor: C.surface, borderWidth: 1, borderColor: C.border, borderRadius: 16, padding: 12, gap: 10 }, chatHeader: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 }, chatTitle: { color: C.ink, fontSize: 13, fontWeight: '700' }, chatStatus: { color: C.inkSubtle, fontSize: 10 }, messageArea: { maxHeight: 380, minHeight: 180, backgroundColor: C.surfaceMuted, borderRadius: 12 }, messageContent: { padding: 10, gap: 9, flexGrow: 1, justifyContent: 'flex-end' }, messageBubble: { maxWidth: '86%', borderRadius: 12, padding: 10, gap: 4 }, myMessage: { alignSelf: 'flex-end', backgroundColor: C.primary }, theirMessage: { alignSelf: 'flex-start', backgroundColor: C.surface, borderWidth: 1, borderColor: C.border }, myMessageRtl: { alignSelf: 'flex-start' }, theirMessageRtl: { alignSelf: 'flex-end' }, messageAuthor: { color: C.inkSubtle, fontSize: 9, fontWeight: '600' }, myMessageAuthor: { color: '#C2FFFD' }, messageBody: { color: C.ink, fontSize: 12, lineHeight: 18 }, myMessageBody: { color: '#FFFFFF' }, messageTime: { color: C.inkSubtle, fontSize: 9, textAlign: 'right' }, myMessageTime: { color: '#C2FFFD' },
  composer: { flexDirection: 'row', alignItems: 'flex-end', gap: 8 }, input: { flex: 1, minHeight: 44, maxHeight: 100, borderWidth: 1, borderColor: C.borderStrong, borderRadius: 11, paddingHorizontal: 11, paddingVertical: 9, color: C.ink, fontSize: 12, backgroundColor: C.surface }, sendButton: { minHeight: 44, paddingHorizontal: 14, borderRadius: 11, backgroundColor: C.primary, alignItems: 'center', justifyContent: 'center' }, sendText: { color: '#FFFFFF', fontSize: 11, fontWeight: '700' }, disabled: { opacity: 0.5 }, errorRow: { padding: 9, backgroundColor: C.dangerSoft, borderRadius: 9, flexDirection: 'row', justifyContent: 'space-between', gap: 8 }, errorText: { color: C.danger, fontSize: 10, flex: 1 }, retry: { color: C.primary, fontSize: 10, fontWeight: '700' },
}));
    cachedStyleTheme = key;
  }
  return cachedStyles;
}
const styles: any = new Proxy({}, { get: (_target, property) => getCachedStyles()[property as string] });

