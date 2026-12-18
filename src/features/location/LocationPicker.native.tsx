import React, { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Camera, Map, Marker } from '@maplibre/maplibre-react-native';
import * as Location from 'expo-location';
import { tokens } from '../../theme/tokens';
import { getActivePalette } from '../../theme/theme';
import type { Coordinates } from './LocationPicker';

type Props = {
  locale: 'es' | 'en' | 'he';
  value: Coordinates | null;
  onChange: (value: Coordinates) => void;
  label?: string;
};

let C: any = getActivePalette();
let cachedStyles: any;
let cachedStyleTheme = '';
function getCachedStyles() {
  const palette = getActivePalette();
  const key = palette.canvas;
  if (!cachedStyles || cachedStyleTheme !== key) {
    C = palette;
    cachedStyles = StyleSheet.create({
const CUSCO: [number, number] = [-71.96746, -13.53195];
const OPENFREEMAP_STYLE = 'https://tiles.openfreemap.org/styles/liberty';

export function LocationPicker({ locale, value, onChange, label }: Props) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [mapUnavailable, setMapUnavailable] = useState(false);

  const copy = locale === 'he'
    ? {
        action: 'קבל מיקום נוכחי',
        title: label || 'מיקום GPS',
        permission: 'בחר נקודה במפה או השתמש במיקום ה־GPS שלך. המיקום נשמר בטופס העבודה.',
        failed: 'לא ניתן לקבל מיקום. בדוק הרשאות GPS.',
        mapFailed: 'המפה אינה זמינה כרגע. עדיין אפשר לשמור מיקום באמצעות GPS.',
      }
    : locale === 'en'
      ? {
          action: 'Use current location',
          title: label || 'GPS location',
          permission: 'Tap the map to select a point or use your current GPS location. The location is saved with the job.',
          failed: 'Could not get your location. Check GPS permissions.',
          mapFailed: 'The map is temporarily unavailable. You can still save a location using GPS.',
        }
      : {
          action: 'Usar ubicación actual',
          title: label || 'Ubicación GPS',
          permission: 'Toca el mapa para elegir un punto o usa tu ubicación GPS actual. La ubicación se guarda con el trabajo.',
          failed: 'No se pudo obtener la ubicación. Revisa los permisos GPS.',
          mapFailed: 'El mapa no está disponible temporalmente. Aún puedes guardar la ubicación mediante GPS.',
        };

  const locate = async () => {
    setBusy(true);
    setError('');
    try {
      const permission = await Location.requestForegroundPermissionsAsync();
      if (!permission.granted) throw new Error(copy.failed);
      const result = await Location.getCurrentPositionAsync({
        accuracy: Location.Accuracy.Balanced,
      });
      onChange({
        latitude: result.coords.latitude,
        longitude: result.coords.longitude,
        accuracy: result.coords.accuracy,
      });
    } catch {
      setError(copy.failed);
    } finally {
      setBusy(false);
    }
  };

  const center: [number, number] = value
    ? [value.longitude, value.latitude]
    : CUSCO;

  return (
    <View style={s.card}>
      <View style={s.top}>
        <Text style={s.title}>{copy.title}</Text>
        <Pressable
          disabled={busy}
          onPress={() => void locate()}
          style={[s.button, busy && s.disabled]}
          accessibilityRole="button"
        >
          <Text style={s.buttonText}>{busy ? '…' : copy.action}</Text>
        </Pressable>
      </View>

      <View style={s.mapFrame}>
        <Map
          style={s.map}
          mapStyle={OPENFREEMAP_STYLE}
          androidView="texture"
          attribution
          compass
          onPress={(event) => {
            const [longitude, latitude] = event.nativeEvent.lngLat;
            onChange({ latitude, longitude });
            setError('');
          }}
          onDidFailLoadingMap={() => setMapUnavailable(true)}
          onDidFinishLoadingMap={() => setMapUnavailable(false)}
        >
          <Camera center={center} zoom={value ? 16 : 13} />
          {value ? (
            <Marker lngLat={[value.longitude, value.latitude]}>
              <View style={s.markerOuter}>
                <View style={s.markerInner} />
              </View>
            </Marker>
          ) : null}
        </Map>
      </View>

      {value ? (
        <Text style={s.coords}>
          {value.latitude.toFixed(6)}, {value.longitude.toFixed(6)}
        </Text>
      ) : (
        <Text style={s.hint}>{copy.permission}</Text>
      )}
      {mapUnavailable ? <Text style={s.error}>{copy.mapFailed}</Text> : null}
      {error ? <Text style={s.error}>{error}</Text> : null}
      <Text style={s.attribution}>© OpenStreetMap contributors · OpenFreeMap</Text>
    </View>
  );
}

const s = StyleSheet.create({
  card: {
    padding: 12,
    borderRadius: 12,
    backgroundColor: C.surfaceMuted,
    borderWidth: 1,
    borderColor: C.border,
    gap: 7,
  },
  top: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 8,
  },
  title: { color: C.ink, fontSize: 12, fontWeight: '800', flexShrink: 1 },
  button: {
    backgroundColor: C.primary,
    paddingVertical: 9,
    paddingHorizontal: 12,
    borderRadius: 9,
  },
  buttonText: { color: '#fff', fontSize: 11, fontWeight: '800' },
  disabled: { opacity: 0.5 },
  mapFrame: {
    height: 190,
    borderRadius: 10,
    overflow: 'hidden',
    backgroundColor: '#e8edf0',
  },
  map: { flex: 1 },
  markerOuter: {
    width: 26,
    height: 26,
    borderRadius: 13,
    backgroundColor: 'rgba(220, 38, 38, 0.22)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  markerInner: {
    width: 12,
    height: 12,
    borderRadius: 6,
    backgroundColor: '#dc2626',
    borderWidth: 2,
    borderColor: '#ffffff',
  },
  coords: { color: C.ink, fontSize: 11, fontVariant: ['tabular-nums'] },
  hint: { color: C.inkMuted, fontSize: 10, lineHeight: 15 },
  error: { color: C.danger, fontSize: 10, lineHeight: 14 },
  attribution: { color: C.inkMuted, fontSize: 9, textAlign: 'right' },
});
    cachedStyleTheme = key;
  }
  return cachedStyles;
}
const s: any = new Proxy({}, { get: (_target, property) => getCachedStyles()[property as string] });

