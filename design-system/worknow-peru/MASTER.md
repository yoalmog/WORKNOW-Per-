# WORKNOW Perú — Master Design System

## Product reasoning
Two-sided local-services marketplace for Peru. The interface must feel dependable, immediate, practical, and safe for booking people who enter a home or business. It is a transactional utility, not a lifestyle or social product.

## Layout pattern
- Desktop: 248px utility sidebar + compact top bar + centered 1120px content canvas.
- Tablet: collapsible navigation, two-column cards only when each column remains at least 320px.
- Mobile: single-column content, compact top bar, bottom navigation, full-width primary actions.
- Main customer flow: value proposition → search/location → service categories → active request.
- Provider flow: availability → earning summary → local job queue → acceptance state.
- Admin flow: operational KPI grid → active jobs → user and dispute queues.

## Visual direction
Harmonized blend of Minimal / Clean, Corporate / Professional, and E-commerce / Product Focused. Use quiet surfaces, generous whitespace, crisp borders, strong typographic hierarchy, one dominant CTA, and focused information density. Avoid generic gradients, glassmorphism, oversized decoration, excessive pills, neon, and emoji icons.

## Color tokens
- Canvas: `#F5F7F5`
- Surface: `#FFFFFF`
- Muted surface: `#F0F4F1`
- Ink: `#172B24`
- Secondary text: `#53645B`
- Subtle text: `#78877F`
- Border: `#E1E9E3`
- Primary: `#087A55`
- Primary hover: `#066747`
- Primary soft: `#E5F4EC`
- Dark hero: `#102C25`
- Accent: `#C88A35`
- Error: `#B6423A`
- Info: `#315F9D`

Body text must maintain 4.5:1 contrast against its background. Never encode a state by color alone; add text and/or an icon.

## Typography
System sans-serif for native platform quality. Spanish default. Heading weights 700–800; body 400–500; labels 600–700. Use tabular numerals for prices, counters, and countdowns. Heading scale: 34/25/20; body 15/14; supporting 12/11.

## Spacing and shape
8pt rhythm. Main card padding 20–24px desktop / 16px mobile. Control height 48px minimum. Card radius 16–22px. Inputs 12px radius. Use one-pixel semantic borders and restrained elevation.

## Interaction and accessibility
- All actions have clear labels, accessible roles, keyboard focus visibility on web, and a disabled state.
- Touch targets should be at least 44×44px.
- Preserve user input after validation errors.
- Show inline validation and clear errors when corrected.
- Support reduced-motion preferences; use only subtle pressed/opacity feedback unless motion adds useful status information.
- Responsive test widths: 375, 768, 1024, 1440px; no horizontal overflow.
- Hebrew mode uses RTL text direction while Spanish remains the launch default.

## Iconography
Use consistent 1.8px stroke SVG icons. No emoji as UI icons. Keep decorative icons inaccessible to screen readers; icon-only actions require accessible labels.
