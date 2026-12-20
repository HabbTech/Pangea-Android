# Pangea Brand — Design Authority

**Status:** authoritative for brand tokens in this repo (see the two-tier rule in `.skills/design-standards/SKILL.md`).
**Enforcement:** `core/ui/src/commonTest/.../theme/PangeaPaletteTest.kt` — if it fails, the palette was accidentally reverted; restore these values, never update the test.
**Full rationale + measurements:** `../porting/reports/color-brand-recommendation.md` (in the project folder, one level above this repo).

## Brand

Pangea = the supercontinent; dinosaur theme. Brand colour **`#F05511` — "FOSSIL"** in leet (F-0-5-5-1-1). Defined as `PangeaFossil` in `core/ui/.../theme/CustomColors.kt`. Used for brand marks.

## Logo and launcher icon

Source: `design/logo/pangea-logo.webp` (2000×2000): the Fossil footprint in contour lines, with pale grey (`#DBE2D7`) contours around it, on white. The launcher icon matches the iOS app icon: white background, the grey contours running to the edges, and the footprint inside the adaptive-icon safe zone so no launcher mask crops it. The themed (monochrome) icon is the footprint alone. Rebuild every density with `scripts/make-launcher-icon.py`; never hand-crop in Android Studio's Image Asset tool.

## Palette — the Pangea iPhone app's colours (v3)

Android matches the Pangea iPhone app pixel for pixel (Ben, 2026-10-18), so when the iPhone app changes a colour, Android follows. The iPhone app has two oranges since its commit `6fdf8738` (18 Oct 2026):

| Orange | Light | Dark | Used for | iOS name | Android |
|---|---|---|---|---|---|
| Tint | Ember `#C2410C` | Fossil Light `#F26A2E` | Orange words, symbols and controls: links, toolbar buttons, switches, the selected tab | `AccentColor`, `pangeaPrimary` | `Ios.colors.tint`, `colorScheme.primary` |
| Fill | Ember `#C2410C` | Ember `#C2410C` | Anything with white words on it: main buttons, your own chat bubbles, badges, group and channel circles | `accentFill` | `Ios.colors.tintFill` |

With the system's contrast setting raised (iOS Increase Contrast; Android 14's Colour contrast at Medium or High) the tint is `#A8380A` in light mode and `#F58A5C` in dark mode. The fill doesn't change.

Every other colour is the matching iOS system colour.

| Role | Light | Dark | iOS name |
|---|---|---|---|
| `primary` / `onPrimary` | `#C2410C` / `#FFFFFF` | `#F26A2E` / `#FFFFFF` | `pangeaPrimary` (app tint) |
| `primaryContainer` / `onPrimaryContainer` | `#FFDBCB` / `#3B0900` | `#7A2E04` / `#FFDBCB` | `pangeaPrimaryContainer` |
| `tertiary` | `#2855A8` | `#B0BFF0` | `pangeaTertiary` (Expert Mode caption) |
| `background`, `surface` | `#F2F2F7` | `#000000` | systemGroupedBackground |
| `surfaceContainer*` (cards, rows) | `#FFFFFF` | `#1C1C1E` | secondarySystemGroupedBackground |
| `onSurface` / `onSurfaceVariant` | `#000000` / `#8A8A8E` | `#FFFFFF` / `#8D8D93` | label / secondaryLabel |
| `outline`, `outlineVariant` | `#C6C6C8` | `#38383A` | separator |
| `secondary` | `#8E8E93` | `#8E8E93` | systemGray |
| `error` | `#FF3B30` | `#FF453A` | systemRed |

The iOS-only colours (fills, grouped-row backgrounds, bubble greys) live in `core/ui/.../ios/IosColors`.

**Contrast:** white on Ember is 5.2:1. Ember on a white card is 5.2:1, and Fossil Light on a dark card (`#1C1C1E`) is 5.6:1. All three pass WCAG AA for body text (4.5:1); `PangeaPaletteTest` checks them. v2 used Fossil for everything, and white on Fossil is 3.5:1; that trade-off ended with v3.

## PangeaFossil (`#F05511`) usage rules

- ✅ The logo's footprint, splash, hero/large graphics, decorative accents.
- ✅ Accent (even text) on dark surfaces — 4.89.
- ✅ Filled chip/badge with dark-rust `#3B0900` text — 4.91.
- ❌ Not the app tint, and not under white text, since v3: those are Ember and Fossil Light (see the palette above).

## Cross-platform

Since v2, Android copies the Pangea iPhone app's look (layout, colours, type, components), not just its hues. iOS defines its colours in `Meshtastic/Extensions/Color.swift`. Where Android deliberately departs from Android conventions to match, `porting/reports/ios-look-android-alternatives.md` (project folder) lists the Android-style option.

## Changelog

- 2026-07-14 — v1: Fossil palette adopted, superseding the interim iOS-blue primary (`56582b3b3`) and inherited Meshtastic green before it. First AA-clean accent palette in the app's history.
- 2026-10-18 — v2: the tint is Fossil `#F05511` with white text in light and dark, and surfaces use iOS system colours, so Android matches the Pangea iPhone app exactly (Ben's decision). Supersedes v1's darkened `#C4430D` / `#FF9F6B` primaries.
- 2026-12-19 — v3: follows the iPhone app's change of 18 Oct 2026 (Pangea-Apple `6fdf8738`, `34c9cdfe`). The tint is Ember `#C2410C` in light mode and Fossil Light `#F26A2E` in dark mode; fills under white text are Ember in both; raised contrast has its own tints. Fossil `#F05511` remains the brand colour of the logo. Made under v2's rule that Android matches the iPhone app, when Ben asked for Android to catch up with it.
