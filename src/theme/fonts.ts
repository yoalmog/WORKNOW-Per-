/** Design-system typography: Wix Madefor Display for headlines (>= 18px), Instrument Sans for everything else.
 * `withFonts` maps each style's fontWeight to the matching loaded font family, because React Native
 * does not synthesise weights for custom fonts.
 */
import { Platform } from 'react-native';

const WIX: Record<string, string> = { '400': 'WixMadeforDisplay_400Regular', '500': 'WixMadeforDisplay_500Medium', '600': 'WixMadeforDisplay_600SemiBold', '700': 'WixMadeforDisplay_700Bold', '800': 'WixMadeforDisplay_800ExtraBold' };
const INSTRUMENT: Record<string, string> = { '400': 'InstrumentSans_400Regular', '500': 'InstrumentSans_500Medium', '600': 'InstrumentSans_600SemiBold', '700': 'InstrumentSans_700Bold' };

let fontsReady = false;
export function setFontsReady(ready: boolean) { fontsReady = ready; }

export function withFonts<T extends Record<string, any>>(styles: T): T {
  if (!fontsReady) return styles;
  const out: Record<string, any> = {};
  for (const key of Object.keys(styles)) {
    const style = styles[key];
    if (style && typeof style === 'object' && typeof style.fontSize === 'number' && !style.fontFamily) {
      const raw = String(style.fontWeight ?? '400');
      const weight = raw === 'bold' ? '700' : raw === 'normal' ? '400' : raw;
      const heading = style.fontSize >= 18;
      const family = heading ? (WIX[weight] ?? WIX['700']) : (INSTRUMENT[weight] ?? (Number(weight) >= 700 ? INSTRUMENT['700'] : INSTRUMENT['400']));
      // Custom families carry their own weight; resetting it avoids double-bolding on web/iOS.
      out[key] = { ...style, fontFamily: family, fontWeight: Platform.OS === 'android' ? undefined : 'normal' };
    } else out[key] = style;
  }
  return out as T;
}
