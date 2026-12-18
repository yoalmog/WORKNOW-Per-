import React, { useState } from 'react';
import { Linking, Platform, Pressable, StyleSheet, Text, View } from 'react-native';
import { tokens } from '../../theme/tokens';
import { getActivePalette } from '../../theme/theme';

export type Coordinates = { latitude: number; longitude: number; accuracy?: number | null };
type Props = { locale: 'es' | 'en' | 'he'; value: Coordinates | null; onChange: (value: Coordinates) => void; label?: string };

let C: any = getActivePalette();
let cachedStyles: any;
let cachedStyleTheme = '';
function getCachedStyles() {
  const palette = getActivePalette();
  const key = palette.canvas;
  if (!cachedStyles || cachedStyleTheme !== key) {
    C = palette;
    cachedStyles = StyleSheet.create({
export function LocationPicker({ locale, value, onChange, label }: Props) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const copy = locale === 'he'
    ? { action: 'קבל מיקום נוכחי', title: label || 'מיקום GPS', permission: 'אפשר גישה למיקום בדפדפן כדי להשתמש ב-GPS.', failed: 'לא ניתן לקבל מיקום. בדוק הרשאות GPS.', map: 'פתח במפה', selected: 'המיקום נשמר לטופס העבודה.' }
    : locale === 'en'
      ? { action: 'Use current location', title: label || 'GPS location', permission: 'Allow browser location access to use GPS.', failed: 'Could not get your location. Check GPS permissions.', map: 'Open map', selected: 'Location added to the job form.' }
      : { action: 'Usar ubicación actual', title: label || 'Ubicación GPS', permission: 'Permite el acceso a la ubicación del navegador para usar GPS.', failed: 'No se pudo obtener la ubicación. Revisa los permisos GPS.', map: 'Abrir mapa', selected: 'Ubicación añadida al formulario.' };

  const locate = () => {
    setError('');
    if (Platform.OS !== 'web' || typeof navigator === 'undefined' || !navigator.geolocation) {
      setError(copy.failed);
      return;
    }
    setBusy(true);
    navigator.geolocation.getCurrentPosition(
      (position) => {
        onChange({ latitude: position.coords.latitude, longitude: position.coords.longitude, accuracy: position.coords.accuracy });
        setBusy(false);
      },
      () => { setError(copy.failed); setBusy(false); },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 30000 },
    );
  };

  const openMap = () => {
    if (value) void Linking.openURL(`https://www.openstreetmap.org/?mlat=${value.latitude}&mlon=${value.longitude}#map=16/${value.latitude}/${value.longitude}`);
  };

  return <View style={s.card}>
    <View style={s.top}><Text style={s.title}>{copy.title}</Text><Pressable disabled={busy} onPress={locate} style={[s.button, busy && s.disabled]}><Text style={s.buttonText}>{busy ? '…' : copy.action}</Text></Pressable></View>
    {value ? <><Text style={s.coords}>{value.latitude.toFixed(6)}, {value.longitude.toFixed(6)}</Text><Text style={s.hint}>{copy.selected}</Text><Pressable onPress={openMap}><Text style={s.link}>{copy.map}</Text></Pressable></> : <Text style={s.hint}>{copy.permission}</Text>}
    {error ? <Text style={s.error}>{error}</Text> : null}
  </View>;
}
const s = StyleSheet.create({ card: { padding: 12, borderRadius: 12, backgroundColor: C.surfaceMuted, borderWidth: 1, borderColor: C.border, gap: 7 }, top: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 8 }, title: { color: C.ink, fontSize: 12, fontWeight: '800' }, button: { backgroundColor: C.primary, paddingVertical: 9, paddingHorizontal: 12, borderRadius: 9 }, buttonText: { color: '#fff', fontSize: 11, fontWeight: '800' }, disabled: { opacity: 0.5 }, coords: { color: C.ink, fontSize: 11, fontVariant: ['tabular-nums'] }, hint: { color: C.inkMuted, fontSize: 10, lineHeight: 15 }, link: { color: C.primary, fontSize: 11, fontWeight: '800' }, error: { color: C.danger, fontSize: 10 } });
    cachedStyleTheme = key;
  }
  return cachedStyles;
}
const s: any = new Proxy({}, { get: (_target, property) => getCachedStyles()[property as string] });

