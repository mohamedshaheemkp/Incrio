# Design Specification — Incrio

Neutral minimalist visual language combining Material 3 emphasized curves with calm iOS-inspired surfaces, grouped lists, and capsule controls.

## 1. Color System

All colors live in [Tokens.kt](../app/src/main/java/com/incrio/app/ui/theme/Tokens.kt). Green is reserved strictly for the Daily `Done` indicator.

| Role | Light | Dark (OLED) | Increased Contrast |
| :--- | :--- | :--- | :--- |
| `surfaceCanvas` | `#F5F5F7` | `#000000` | `#FFFFFF` / `#000000` |
| `surfaceCard` | `#FFFFFF` | `#111113` | `#F5F5F7` / `#111113` |
| `surfaceSubtle` | `#EAEAEF` | `#1C1C1F` | `#E5E5EA` / `#222226` |
| `textPrimary` | `#0B0B0D` | `#F5F5F7` | `#000000` / `#FFFFFF` |
| `textSecondary` | `#5A5A62` | `#A0A0A8` | `#2C2C30` / `#E5E5EA` |
| `actionPrimary` | `#111113` | `#F5F5F7` | `#000000` / `#FFFFFF` |
| `statusDone` | `#16793B` | `#34C759` | `#074F23` / `#5CE07D` |
| `statusError` | `#C42B27` | `#FF6961` | `#9E1C1A` / `#FF8F8A` |
| `widgetSurface` | `#111113` | `#111113` | `#0B0B0D` |
| `widgetCount` | `#F5F5F7` | `#F5F5F7` | `#FFFFFF` |

- Standard palettes satisfy WCAG AA (`4.5:1` text, `3:1` controls).
- Increased contrast palettes satisfy WCAG AAA (`7:1` text, `4.5:1` controls).

## 2. Typography & Brand

- **Typeface:** Bundled offline upright Inter variable font (`app/src/main/res/font/inter_variable.ttf`).
- **Counters:** Shared `5×7` circular dot-matrix glyphs (`DotMatrixGlyphs` / `DotMatrixRenderer`) with `76%` dot fill ratio and `2`-column digit gaps. Zero-padded to at least 3 digits (`024`).
- **Brand:** **Flat Ascending Bars + Dot** — three harmonic `2:3:4` flat rounded capsules + matching circular dot (`incrio_symbol.xml` + live `Inter Medium` **`Incrio.`** lockup). The adaptive launcher icon uses a flat matte obsidian background (`#0E0E10`), two muted neutral bars (`#7E8088`), and a crisp white `i` bar and dot (`#F5F5F7`) centered at `0.68` scale with no glass rims, gradients, or glows (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`).

## 3. Fluid Motion (`IncrioMotion.kt`)

- **Navigation:** `AnimatedContent` horizontal slide + fade (`300 ms`, emphasized decel `(0.2, 0, 0, 1)`).
- **Touch Physics:** Spring press scale (`0.97f` cards/buttons, `0.92f` icon buttons).
- **Segmented Controls:** Spring-sliding active capsule pill (`dampingRatio = 0.85f`, `stiffness = 420f`).
- **Counter Updates:** Vertical tick + gentle spring pop (`1.06f → 1f`).
- **Accessibility:** Collapses to `0 ms` when system reduced motion or animator scale `0` is enabled.

## 4. App Screens

1. **Trackers Home:** Clean lockup + `Sync` / `Settings` / `+` actions, large `Trackers` title, calm cards (`name`, `mode`, optional `Done` pill, dot-matrix count).
2. **Tracker Detail:** Hero dot-matrix counter, `+1` / `Undo` capsules, sliding `Daily / Frequency` toggle, grouped settings rows, reverse-chronological `RECENT` history log.
3. **Widget Settings:** Live obsidian preview stage, sliding `Small / Medium / Large` preview selector, grouped `Show label` toggle.
4. **Appearance Settings:** Live preview card, sliding `Theme` & `Contrast` selectors, offline/privacy summary.
5. **Add a Widget Guide:** Clean numbered grouped steps.

## 5. Responsive Home-Screen Widgets

| Bucket | Size | Layout |
| :--- | :--- | :--- |
| **Compact (`1×1`)** | `96×96 dp` | Centered dot-matrix counter only |
| **Wide (`2×1`)** | `190×96 dp` | Counter + optional single-line label |
| **Square (`2×2`)** | `190×190 dp` | Label + counter + mode / `DONE TODAY` |

Corners follow `system_app_widget_background_radius` on API 31+ (`24 dp` fallback on API 26–30).

## 6. Figma Reference

Minimalist redesign & interactive prototypes: [Incrio — Minimalist UI Redesign](https://www.figma.com/design/XPfjIE8WlrbetLRFDVXgFf).
