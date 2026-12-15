---
name: "Kolam Muggulu — Material 3 Expressive Dark Studio"
description: "Warm dark studio design system for the Kolam Muggulu Android app, pairing deep charcoal surfaces with terracotta-amber accents, bronze pill containers, and vibrant emerald alignment indicators."
---

## Overview

Kolam Muggulu is an interactive South Indian Pulli Kolam and Muggulu art studio for learning, drawing, projecting in AR, and curating traditional dot-grid patterns. The design language follows **Material 3 Expressive** (Android 15/16) in a **Dark Studio Mode** where glowing Kolam geometry is the undisputed hero.

- **Brand Personality:** Tactile, meditative, precise, and culturally rooted yet unmistakably modern Android.
- **Target Audience:** Kolam learners, festival practitioners (Margazhi, Pongal), and digital folk-art creators.
- **Core Aesthetic:** Deep warm charcoal canvas with ultra-compact floating chrome, expressive 24px–28px rounded cards, pill-shaped controls, connected shape-morphing toggle groups, and grouped dropdown menus without harsh horizontal divider lines.

## Colors

The palette anchors on a deep warm charcoal studio canvas (`#141214`) so white Pulli dots and multi-colored Sikku Kolam loops glow with high clarity without pure-black halation.

- **Primary (`#E8A062`):** Warm amber/terracotta for primary FABs, active playback sliders, and key studio actions.
- **Secondary Container (`#5A3620`):** Deep bronze container for selected pills, active navigation tabs, and active tool toggles.
- **Tertiary / Emerald (`#22C55E`):** Vibrant emerald green for alignment guides, AR floor lock states, and Pulli dot-count badges.
- **Surfaces:** Tonal steps from `#141214` (canvas) to `#1E1B1E` (dock/card) and `#262225` (elevated control/menu) with subtle 1px hairline borders (`#3A3337`).

```yaml
colors:
  primary: "#E8A062"
  on-primary: "#3D1D00"
  primary-container: "#5A3620"
  on-primary-container: "#FFDCC2"
  secondary: "#D7A98C"
  on-secondary: "#3B2212"
  secondary-container: "#5A3620"
  on-secondary-container: "#FFDCC2"
  tertiary: "#22C55E"
  on-tertiary: "#002E10"
  tertiary-container: "#0F3D20"
  on-tertiary-container: "#86EFAC"
  error: "#FFB4AB"
  on-error: "#690005"
  error-container: "#93000A"
  on-error-container: "#FFDAD6"
  background: "#141214"
  on-background: "#F2ECEE"
  surface: "#141214"
  surface-dim: "#0F0D0F"
  surface-container-low: "#1E1B1E"
  surface-container: "#262225"
  surface-container-high: "#302B2F"
  surface-container-highest: "#3B3539"
  on-surface: "#F2ECEE"
  on-surface-variant: "#C7BDBF"
  outline: "#8E8386"
  outline-variant: "#3A3337"
  kolam-gold: "#F5C451"
  kolam-coral: "#F97316"
  kolam-magenta: "#EC4899"
  kolam-teal: "#14B8A6"
  scrim: "#000000"
```

## Typography

**Outfit** provides clean geometric sans-serif headings with crisp modern proportions. **Ubuntu** handles functional body copy and compact Android UI labels. **Roboto Mono** renders all Pulli dot counts, step indices, zoom percentages, and pattern formulas (`tabular-nums`) for effortless scanning.

```yaml
typography:
  display-lg:
    fontFamily: "Outfit"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Outfit"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Outfit"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: -0.2px
  headline-lg-mobile:
    fontFamily: "Outfit"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.15px
  title-md:
    fontFamily: "Outfit"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Ubuntu"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.1px
  body-sm:
    fontFamily: "Ubuntu"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.2px
  label-lg:
    fontFamily: "Outfit"
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Outfit"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Ubuntu"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.3px
  mono-md:
    fontFamily: "Roboto Mono"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Roboto Mono"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first Android studio layout (`390px` frame) with maximum open canvas breathing room. Top and bottom chrome float over the full-bleed dark dot-grid or AR camera viewport with generous edge margins (`16px`) and compact vertical footprints.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  page-margin: 16px
```

## Elevation & Depth

Tonal layering replaces heavy drop shadows. Elevated floating docks, playback pills, and grouped menus sit on `surface-container-low` (`#1E1B1E`) and `surface-container` (`#262225`) with subtle 1px hairline borders (`border-outline-variant`) and soft dark ambient elevation (`shadow-lg`) only on floating toolbars and bottom sheets. Never use harsh horizontal divider lines inside menus or cards—separate groups using rounded-container spacing (`8px`–`12px` gaps).

## Shapes

Material 3 Expressive rounded geometry:
- Floating studio docks and cards use `24px` (`xl`) to `28px` (`2xl`) corner radii.
- Action pills, filter chips, and floating navigation docks use `9999px` (`full`).
- Connected shape-morphing toggle groups pair `9999px` outer ends with `8px` (`DEFAULT`) or `12px` (`md`) inner junctions, morphing the active segment to `9999px` or `16px` (`lg`).
- Prominent Play/Pause and Studio FABs use expressive squircle geometry (`16px` `lg` or `20px`).

```yaml
rounded:
  sm: 4px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  xl: 24px
  2xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Spring-inspired Material 3 Expressive transitions. Toggle pills and shape-morphing segments snap cleanly in `150ms`, while grouped menus and bottom studio docks enter with an expressive decelerating curve.

```yaml
motion:
  state-change:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  shape-morph:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
  surface-enter:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Tone:** Warm, encouraging, and studio-precise. Use authentic South Indian Kolam terminology (`Pulli`, `Sikku`, `Muggulu`, `Margazhi`, `Pongal`, `1-Stroke`).
- **Capitalisation:** Title Case for pattern titles and primary tabs (`Home`, `Draw`, `AR`, `Saved`); Sentence case for hints and status pills (`Floor Locked · 1.2m`).
- **Numeric Readouts:** Always format dot counts, formulas, and percentages in `Roboto Mono` with `tabular-nums` (`41 Pulli · 3 loops`, `1-9-1`, `100%`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Dropdown Menu** → `@components/dropdown-menu.html` — `dropdown-menu-standard`, `dropdown-menu-with-icon`, `dropdown-menu-with-submenu`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
