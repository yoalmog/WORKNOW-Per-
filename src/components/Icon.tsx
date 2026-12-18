import React from 'react';
import Svg, { Circle, Line, Path, Polyline, Rect } from 'react-native-svg';

export type IconName =
  | 'home' | 'clipboard' | 'user' | 'settings' | 'help' | 'map-pin' | 'search'
  | 'bell' | 'plus' | 'arrow-right' | 'check' | 'clock' | 'star' | 'shield-check'
  | 'wrench' | 'zap' | 'toolbox' | 'spray' | 'paintbrush' | 'leaf' | 'droplet'
  | 'wallet' | 'credit-card' | 'calendar' | 'camera' | 'message' | 'route'
  | 'users' | 'briefcase' | 'chart' | 'chevron-right' | 'x' | 'refresh'
  | 'building' | 'sparkles' | 'list' | 'circle-check' | 'info' | 'phone'
  | 'arrow-up-right' | 'menu' | 'lock' | 'upload' | 'file-check' | 'house'
  | 'timer' | 'navigation' | 'receipt' | 'globe' | 'filter' | 'external-link'
  | 'eye' | 'eye-off' | 'mail-check' | 'alert-circle' | 'check-circle' | 'log-out';

type Props = { name: IconName; size?: number; color?: string; strokeWidth?: number };

export function Icon({ name, size = 20, color = '#53645B', strokeWidth = 1.8 }: Props) {
  const common = { stroke: color, strokeWidth, strokeLinecap: 'round' as const, strokeLinejoin: 'round' as const, fill: 'none' };
  const shapes: Record<IconName, React.ReactNode> = {
    home: <><Path {...common} d="m3 10 9-7 9 7"/><Path {...common} d="M5 9v11h14V9M9 20v-6h6v6"/></>,
    clipboard: <><Rect {...common} x="5" y="4" width="14" height="17" rx="2"/><Path {...common} d="M9 4.5V3h6v1.5M8 10h8M8 14h8M8 18h5"/></>,
    user: <><Circle {...common} cx="12" cy="8" r="3.5"/><Path {...common} d="M5 21a7 7 0 0 1 14 0"/></>,
    settings: <><Circle {...common} cx="12" cy="12" r="3"/><Path {...common} d="m19.4 15 .1.1 1.4 1.1-1.4 2.4-1.7-.6a8 8 0 0 1-1.5.9l-.3 1.8h-2.8l-.3-1.8a8 8 0 0 1-1.5-.9l-1.7.6-1.4-2.4 1.4-1.1a8 8 0 0 1 0-1.8l-1.4-1.1 1.4-2.4 1.7.6a8 8 0 0 1 1.5-.9l.3-1.8h2.8l.3 1.8a8 8 0 0 1 1.5.9l1.7-.6 1.4 2.4-1.4 1.1a8 8 0 0 1 0 1.8Z" transform="translate(-1 -1)"/></>,
    help: <><Circle {...common} cx="12" cy="12" r="9"/><Path {...common} d="M9.7 9a2.4 2.4 0 1 1 4.1 1.7c-1.1 1.1-1.8 1.3-1.8 3"/><Line {...common} x1="12" y1="17.5" x2="12" y2="17.6"/></>,
    'map-pin': <><Path {...common} d="M20 10c0 5-8 11-8 11S4 15 4 10a8 8 0 1 1 16 0Z"/><Circle {...common} cx="12" cy="10" r="2.5"/></>,
    search: <><Circle {...common} cx="10.8" cy="10.8" r="6.8"/><Path {...common} d="m16 16 5 5"/></>,
    bell: <><Path {...common} d="M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9ZM10 21h4"/></>,
    plus: <><Path {...common} d="M12 5v14M5 12h14"/></>,
    'arrow-right': <><Path {...common} d="M5 12h14M13 6l6 6-6 6"/></>,
    check: <Path {...common} d="m5 12 4 4L19 6"/>,
    clock: <><Circle {...common} cx="12" cy="12" r="9"/><Path {...common} d="M12 7v5l3 2"/></>,
    star: <Path {...common} d="m12 3 2.7 5.5 6.1.9-4.4 4.3 1 6.1-5.4-2.9-5.4 2.9 1-6.1-4.4-4.3 6.1-.9L12 3Z"/>,
    'shield-check': <><Path {...common} d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11Z"/><Path {...common} d="m9 12 2 2 4-4"/></>,
    wrench: <Path {...common} d="M14.7 6.3a5 5 0 0 0-6.4 6.4L3 18l3 3 5.3-5.3a5 5 0 0 0 6.4-6.4L14 12l-3-3 3.7-2.7Z"/>,
    zap: <Path {...common} d="m13 2-3 9h7l-6 11 2-9H6l7-11Z"/>,
    toolbox: <><Rect {...common} x="3" y="8" width="18" height="13" rx="2"/><Path {...common} d="M8 8V5h8v3M3 13h18M10 13v2h4v-2"/></>,
    spray: <><Path {...common} d="M5 8h10l2 3v10H5zM8 8V5h5l2 3M15 5h5M18 3v2"/><Path {...common} d="M17 13h2M17 16h3"/></>,
    paintbrush: <><Path {...common} d="m14 4 6 6M12 6l6 6M4 20c1-3 3-4 6-4l9-9-5-5-9 9c0 3-1 5-4 6 1 1 2 2 3 3Z"/></>,
    leaf: <><Path {...common} d="M20 4C11 4 5 7 5 14a6 6 0 0 0 6 6c7 0 9-7 9-16Z"/><Path {...common} d="M4 21c3-5 7-8 12-11"/></>,
    droplet: <><Path {...common} d="M12 22a7 7 0 0 0 7-7c0-4-7-13-7-13S5 11 5 15a7 7 0 0 0 7 7Z"/><Path {...common} d="M9 16a3 3 0 0 0 3 3"/></>,
    wallet: <><Rect {...common} x="3" y="5" width="18" height="15" rx="2"/><Path {...common} d="M3 9h18M16 14h2"/></>,
    'credit-card': <><Rect {...common} x="2.5" y="5" width="19" height="14" rx="2"/><Path {...common} d="M3 10h18M7 15h3"/></>,
    calendar: <><Rect {...common} x="3" y="5" width="18" height="16" rx="2"/><Path {...common} d="M16 3v4M8 3v4M3 10h18"/></>,
    camera: <><Path {...common} d="M4 8h3l2-3h6l2 3h3a2 2 0 0 1 2 2v9H2v-9a2 2 0 0 1 2-2Z"/><Circle {...common} cx="12" cy="13" r="3.2"/></>,
    message: <><Path {...common} d="M21 11.5a8.5 8.5 0 0 1-9 8.5 9 9 0 0 1-4-.9L3 21l1.8-4.2A8 8 0 0 1 3 11.5 8.5 8.5 0 0 1 12 3a8.5 8.5 0 0 1 9 8.5Z"/><Path {...common} d="M8 12h8M8 9h5"/></>,
    route: <><Circle {...common} cx="6" cy="18" r="2.5"/><Circle {...common} cx="18" cy="6" r="2.5"/><Path {...common} d="M8.5 18c6 0 1-6 7-6M15.5 6c-6 0-1 6-7 6"/></>,
    users: <><Path {...common} d="M16 21v-2a4 4 0 0 0-4-4H7a4 4 0 0 0-4 4v2M9.5 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM17 3.3a4 4 0 0 1 0 7.4M21 21v-2a4 4 0 0 0-3-3.9"/></>,
    briefcase: <><Rect {...common} x="3" y="7" width="18" height="14" rx="2"/><Path {...common} d="M8 7V4h8v3M3 12h18M10 12v2h4v-2"/></>,
    chart: <><Path {...common} d="M3 3v18h18"/><Path {...common} d="m7 14 4-4 3 3 6-7"/></>,
    'chevron-right': <Path {...common} d="m9 18 6-6-6-6"/>,
    x: <Path {...common} d="m18 6-12 12M6 6l12 12"/>,
    refresh: <><Path {...common} d="M20 7v5h-5M4 17v-5h5"/><Path {...common} d="M5.5 9A7 7 0 0 1 18 6l2 6M4 12l2 6a7 7 0 0 0 12.5-3"/></>,
    building: <><Rect {...common} x="4" y="3" width="16" height="18" rx="2"/><Path {...common} d="M8 7h2M14 7h2M8 11h2M14 11h2M8 15h2M14 15h2M10 21v-3h4v3"/></>,
    sparkles: <><Path {...common} d="m12 3 1.5 5.5L19 10l-5.5 1.5L12 17l-1.5-5.5L5 10l5.5-1.5L12 3Z"/><Path {...common} d="m19 15 .8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8L19 15Z"/></>,
    list: <><Path {...common} d="M9 6h12M9 12h12M9 18h12"/><Path {...common} d="M3 6h.01M3 12h.01M3 18h.01"/></>,
    'circle-check': <><Circle {...common} cx="12" cy="12" r="9"/><Path {...common} d="m8 12 2.5 2.5L16 9"/></>,
    info: <><Circle {...common} cx="12" cy="12" r="9"/><Path {...common} d="M12 11v5M12 8h.01"/></>,
    phone: <Path {...common} d="M21 16.5v2.7a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 1.1 3.4 2 2 0 0 1 3.1 1.2h2.7a2 2 0 0 1 2 1.7l.4 2.8a2 2 0 0 1-.6 1.7L6.3 8.7a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 1.7-.6l2.8.4a2 2 0 0 1 1.9 2.3Z"/>,
    'arrow-up-right': <><Path {...common} d="M7 17 17 7M7 7h10v10"/></>,
    menu: <><Path {...common} d="M4 6h16M4 12h16M4 18h16"/></>,
    lock: <><Rect {...common} x="4" y="10" width="16" height="11" rx="2"/><Path {...common} d="M8 10V7a4 4 0 0 1 8 0v3M12 14v3"/></>,
    upload: <><Path {...common} d="M12 16V4M7 9l5-5 5 5M4 17v3h16v-3"/></>,
    'file-check': <><Path {...common} d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/><Path {...common} d="M14 2v6h6M8 15l2.5 2.5L16 12"/></>,
    house: <><Path {...common} d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V10Z"/><Path {...common} d="M9 21v-7h6v7"/></>,
    timer: <><Circle {...common} cx="12" cy="13" r="8"/><Path {...common} d="M12 9v4l2.5 1.5M9 2h6M12 2v3M18.5 6.5l1.5-1.5"/></>,
    navigation: <><Path {...common} d="m3 3 7.5 18 3-7.5L21 10.5 3 3Z"/><Path {...common} d="m10.5 13.5 5 5"/></>,
    receipt: <><Path {...common} d="M5 3h14v18l-3-2-4 2-4-2-3 2V3Z"/><Path {...common} d="M8 8h8M8 12h8M8 16h4"/></>,
    globe: <><Circle {...common} cx="12" cy="12" r="9"/><Path {...common} d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/></>,
    filter: <><Path {...common} d="M4 6h16M7 12h10M10 18h4"/><Circle {...common} cx="8" cy="6" r="1.5"/><Circle {...common} cx="15" cy="12" r="1.5"/></>,
    'external-link': <><Path {...common} d="M14 3h7v7M21 3 10 14"/><Path {...common} d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/></>,
    eye: <><Path {...common} d="M2.5 12s3.3-6 9.5-6 9.5 6 9.5 6-3.3 6-9.5 6-9.5-6-9.5-6Z"/><Circle {...common} cx="12" cy="12" r="2.5"/></>,
    'eye-off': <><Path {...common} d="m3 3 18 18M10.6 6.2A10.9 10.9 0 0 1 12 6c6.2 0 9.5 6 9.5 6a15 15 0 0 1-3.2 3.8M6.2 6.3C3.8 7.8 2.5 12 2.5 12s3.3 6 9.5 6c.8 0 1.6-.1 2.3-.3"/><Path {...common} d="M9.9 9.9a3 3 0 0 0 4.2 4.2"/></>,
    'mail-check': <><Rect {...common} x="3" y="5" width="18" height="14" rx="2"/><Path {...common} d="m4 7 8 6 8-6"/><Path {...common} d="m15 17 2 2 4-4"/></>,
    'alert-circle': <><Circle {...common} cx="12" cy="12" r="9"/><Path {...common} d="M12 7v6M12 17h.01"/></>,
    'check-circle': <><Circle {...common} cx="12" cy="12" r="9"/><Path {...common} d="m8 12 2.5 2.5L16 9"/></>,
    'log-out': <><Path {...common} d="M10 17l5-5-5-5M15 12H3"/><Path {...common} d="M12 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-6"/></>,
  };
  return <Svg width={size} height={size} viewBox="0 0 24 24" fill="none" accessible={false}>{shapes[name]}</Svg>;
}
