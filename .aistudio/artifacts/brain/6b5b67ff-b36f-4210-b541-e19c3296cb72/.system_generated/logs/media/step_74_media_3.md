---
name: "WORKNOW Perú"
description: "Modern, trustworthy mobile marketplace design system for connecting clients with verified local tradespeople and service professionals across Peru."
---

## Overview

WORKNOW Perú is a modern, reliable service marketplace built to feel approachable, fast, and trustworthy for both homeowners and skilled tradespeople. The visual language balances **Corporate / Modern** clarity with warm, human craftsmanship: crisp white cards rest over cool-tinted neutral surfaces, anchored by a deep Peruvian Teal (`#006161` / `#0D7C7B`) that signals professionalism and reliability, while warm amber stars and emerald availability badges provide instant scanability.

The primary experience is **light-first** for bright outdoor and on-the-go legibility, with full **dark mode** support for evening browsing and settings. Every screen prioritizes one clear action per card, generous breathing room, and unmistakable status cues.

## Colors

The palette is anchored by a deep, confident **Peruvian Teal** (`#006161` primary, `#0D7C7B` primary-container) for hero headers, primary CTAs, and active navigation states. Neutral surfaces use a subtle cool-teal tint (`#F6FAF9` background, `#FFFFFF` lowest-elevation cards) to keep the interface crisp without feeling sterile. Semantic accents—**Rating Gold** (`#F59E0B`) for star reviews and **Available Green** (`#15803D` / `#DCFCE7`) for live availability—are reserved strictly for status and trust signals.

```yaml
colors:
  rating-star: "#F59E0B"
  success: "#15803D"
  on-success: "#FFFFFF"
  success-container: "#DCFCE7"
  on-success-container: "#14532D"
  light:
    primary: "#006161"
    on-primary: "#FFFFFF"
    primary-container: "#0D7C7B"
    on-primary-container: "#C2FFFD"
    secondary: "#446463"
    on-secondary: "#FFFFFF"
    secondary-container: "#C4E6E5"
    on-secondary-container: "#496867"
    tertiary: "#854524"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#A35D39"
    on-tertiary-container: "#FFF1EB"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F6FAF9"
    on-background: "#181C1C"
    surface: "#F6FAF9"
    surface-dim: "#D7DBDA"
    surface-bright: "#F6FAF9"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F1F4F3"
    surface-container: "#EBEFEE"
    surface-container-high: "#E5E9E8"
    surface-container-highest: "#DFE3E2"
    on-surface: "#181C1C"
    surface-variant: "#D9E5E4"
    on-surface-variant: "#3E4948"
    outline: "#6E7979"
    outline-variant: "#BDC9C8"
    inverse-surface: "#2D3131"
    inverse-on-surface: "#EEF1F0"
    inverse-primary: "#7BD5D4"
    shadow: "#000000"
    scrim: "#000000"
  dark:
    primary: "#7BD5D4"
    on-primary: "#003736"
    primary-container: "#0D7C7B"
    on-primary-container: "#C2FFFD"
    secondary: "#ABCDCC"
    on-secondary: "#153535"
    secondary-container: "#2F4E4E"
    on-secondary-container: "#9DBFBE"
    tertiary: "#FFB693"
    on-tertiary: "#552002"
    tertiary-container: "#A35D39"
    on-tertiary-container: "#FFF1EB"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#101414"
    on-background: "#DFE3E2"
    surface: "#101414"
    surface-dim: "#101414"
    surface-bright: "#353A3A"
    surface-container-lowest: "#0B0F0F"
    surface-container-low: "#181C1C"
    surface-container: "#1C2020"
    surface-container-high: "#262B2B"
    surface-container-highest: "#313635"
    on-surface: "#DFE3E2"
    surface-variant: "#3E4948"
    on-surface-variant: "#BDC9C8"
    outline: "#879392"
    outline-variant: "#3E4948"
    inverse-surface: "#DFE3E2"
    inverse-on-surface: "#2D3131"
    inverse-primary: "#006A69"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

**Wix Madefor Display** brings friendly geometric confidence to hero headlines and section titles, while **Instrument Sans** delivers crisp legibility for service categories, ratings, and job descriptions. **Source Code Pro** is reserved for tabular metrics, distances, and order IDs. All numeric values (ratings, review counts, distances, prices in S/) use `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Wix Madefor Display"
    fontSize: 26px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: -0.3px
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: -0.1px
  title-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.2px
  mono-sm:
    fontFamily: "Source Code Pro"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile screens use a **Fluid Single-Column Grid** (`390px` viewport) with `16px` horizontal page margins and `12px`–`16px` card gutters on a strict `4px` / `8px` spacing scale. Desktop views (such as the Admin Panel) expand into a **12-Column Fixed-Max-Width Grid** (`max-w-7xl`, `24px` gutters). Keep internal card padding (`12px`–`16px`) distinct from vertical section spacing (`20px`–`24px`).

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on **tonal surface layering** paired with **soft ambient shadows** on elevated interactive cards (such as the floating search bar, quick-action tiles, and featured professional cards). Cards sit on `#FFFFFF` (`surface-container-lowest`) over `#F6FAF9` (`surface`) with `1px` subtle `outline-variant` borders (`opacity-40`) and gentle `shadow-sm` / `shadow-md` elevation rather than heavy borders.

## Shapes

Approachable, tactile geometry defines every control: primary buttons and status pills use `full` (`9999px`) pill radii; cards, search inputs, and quick-action tiles use `lg` (`16px`) or `md` (`12px`); hero header containers curve smoothly at the bottom (`xl` `24px`) to transition into the content canvas.

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Interactions feel crisp and responsive. Button presses, tab switches, and favorite toggles settle within `120ms`, while sheets and drawers enter with a smooth `240ms` deceleration curve. Only `transform`, `opacity`, and color properties animate.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Direct, helpful, and encouraging in Peruvian Spanish (e.g., *"Encuentra el profesional ideal"*, *"Publicar Trabajo"*). Avoid corporate jargon or overly formal phrasing.
- **Capitalisation:** Sentence case for headlines, prompts, and descriptions; Title Case for primary action tiles and navigation labels (*Publicar Trabajo*, *Buscar Profesionales*, *Mis Trabajos*).
- **Terminology:** Always use *Profesional* (not *Trabajador* or *Proveedor*), *Trabajo* (for posted requests), and *Reseñas* (for reviews).
- **Numbers & units:** Star ratings to one decimal place (`4.8`), distances in kilometers (`2.1 km`), and currency in Peruvian Soles (`S/ 120`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Avatar** → `@components/avatar.html` — `avatar-image`, `avatar-editable`
- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`
