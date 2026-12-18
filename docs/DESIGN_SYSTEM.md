# WORKNOW Perú — UI/UX design system

## Skill application note

The `AI_PROJECT_PROMPT.txt` upload embeds the complete `ui-ux-pro-max` Skill content. The separate file named `SKILL.md` was not attached as a separate workspace file, and the local `ui-ux-pro-max` CLI assets/search script were not present in the workspace. The skill's design architecture and quality checklist were therefore applied manually and recorded in `design-system/worknow-peru/`.

The 21st.dev Templates catalogue and Dashboard Components category were inspected as a source of layout inspiration. The category describes dashboard building blocks such as stat tiles, chart cards, data tables, sidebars, activity feeds and full shells; WORKNOW uses the applicable restrained sidebar + metric-card + operations-row patterns. No full site or component was copied, and no external component was installed. References: https://21st.dev/community/templates and https://21st.dev/community/components/s/dashboard.

## Product/industry reasoning

WORKNOW is a two-sided local-services marketplace. The interface must support fast job publishing, clear price display, professional trust signals, provider availability, and customer approval. The visual tone should feel safe, dependable, quick, and practical for household services in Peru.

## Combined visual style

The three selected directions are blended:

- **Minimal / Clean:** quiet surfaces, whitespace, simple hierarchy, restrained borders.
- **Corporate / Professional:** legible typography, trustworthy dark-green/navy anchors, clear statuses.
- **E-commerce / Product-focused:** strong product cards, obvious price emphasis, compact conversion flow.

Avoid neon, generic AI gradients, dense glass panels, emoji icons, excessive badges, and decoration without a task purpose.

## Color and contrast

| Token | Value | Purpose |
|---|---|---|
| Canvas | `#F5F7F5` | Page background |
| Surface | `#FFFFFF` | Cards and inputs |
| Surface muted | `#F0F4F1` | Quiet supporting areas |
| Ink | `#172B24` | Primary text |
| Ink muted | `#53645B` | Secondary text |
| Ink subtle | `#65756C` | Supporting text |
| Border | `#E1E9E3` | Dividers and boundaries |
| Primary | `#087A55` | Primary action and brand |
| Primary hover | `#066747` | Hover/pressed action tone |
| Primary soft | `#E5F4EC` | Selected/positive surfaces |
| Navy | `#102C25` | Hero and professional surfaces |
| Accent | `#C88A35` | Secondary attention / timers |
| Danger | `#B6423A` | Destructive actions and errors |
| Info | `#315F9D` | Information states |

Body text colors were checked against white and the main canvas. The `inkSubtle` token was darkened to meet the 4.5:1 body-text requirement. Status uses icon/text as well as color so it is not color-only.

## Typography and layout

System sans-serif is used for native platform rendering. Spanish is the primary product language. Headings use weight 800–900; labels use 700–900; body text uses 400–600. Prices and timers use tabular numerals. The page uses a desktop utility sidebar, centered content canvas, and mobile bottom navigation.

## Icon system

`src/components/Icon.tsx` contains a small, typed SVG icon system with a consistent 1.8px outline stroke. UI icons are not emoji. The SVG package is `react-native-svg` 15.16.0, aligned with the Expo SDK reference. Source: https://docs.expo.dev/versions/latest/sdk/svg/.

## Responsive and accessibility review

- Breakpoints: mobile below 700px, tablet 700–1023px, desktop 1024px and above.
- On mobile, role selection remains visible and navigation moves to a bottom bar.
- Buttons have accessible labels and disabled state; primary actions are at least 48px high.
- Focusable primary buttons and category cards show a visible focus ring on keyboard focus.
- Press feedback uses opacity only; there are no decorative motion transitions that could conflict with reduced-motion preferences.
- Form fields have explicit labels, preserve values after validation errors, and show validation feedback.
- Hebrew mode activates RTL layout direction and RTL text styling on key headings and form labels. The launch language remains Spanish.

Recommended manual viewport checks before release: 375px, 768px, 1024px and 1440px. Native Android/iOS device QA remains outstanding.

## Page-specific rules

W3C-style tokens are exported to `design-system/worknow-peru/tokens.json`; CSS variables are in `tokens.css`; React Native tokens are in `src/theme/tokens.ts`. See the page overrides in `design-system/worknow-peru/pages/` before implementing a new screen.
