import { tokens } from './tokens';

export type ThemeMode = 'system' | 'light' | 'dark';
let activeMode: ThemeMode = 'system';
let systemScheme: 'light' | 'dark' = 'light';

export function setActiveTheme(mode: ThemeMode, scheme: 'light' | 'dark' | null | undefined) {
  activeMode = mode;
  systemScheme = scheme === 'dark' ? 'dark' : 'light';
}

export function getActiveTheme(): 'light' | 'dark' {
  return activeMode === 'system' ? systemScheme : activeMode;
}

export function getActivePalette() {
  return getActiveTheme() === 'dark' ? tokens.dark : tokens.color;
}
