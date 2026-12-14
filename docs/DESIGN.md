# Design Specification — Incrio

> [!NOTE]
> **Calibration Pending:** Reference screenshots ([Screenshot 2026-12-15 004856.png](../references/Screenshot%202026-12-15%20004856.png), [Screenshot 2026-12-15 005156.png](../references/Screenshot%202026-12-15%20005156.png)) are stored in `references/`. Baseline tokens below reflect the requested monochromatic dot-matrix direction and will be calibrated against those references before Phase 3/4 UI implementation.

## 1. Visual Identity

- **Aesthetic:** Minimal, monochromatic, utilitarian hardware feel inspired by Nothing OS, with an independent identity.
- **Restraint:** No gradients, drop shadows, progress rings, streak icons, or decorative clutter. The dot-matrix numeral is the hero element.

## 2. Color System

### Companion App Palette
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `BackgroundPrimary` | `#0A0A0B` | Main app canvas |
| `SurfaceCard` | `#141416` | Tracker cards, sheets, history rows |
| `SurfaceElevated` | `#1E1E22` | Inputs, buttons, pressed states |
| `BorderSubtle` | `#2A2A2F` | 1dp hairline dividers / outlines |
| `InkPrimary` | `#F5F5F7` | Primary text, active dots |
| `InkSecondary` | `#8E8E93` | Labels, timestamps, metadata |
| `InkMuted` | `#3A3A40` | Inactive dot grid cells (if enabled) |
| `AccentNegative` | `#FF453A` | Destructive actions only (Reset / Delete) |

### Widget Color Presets (Per Widget)
| Preset | Background | Active Dots | Label |
| :--- | :--- | :--- | :--- |
| **Obsidian / Chalk (Default)** | `#0D0D0F` | `#F5F5F7` | `#8E8E93` |
| **Void / Pure White** | `#000000` | `#FFFFFF` | `#A1A1AA` |
| **Graphite / Silver** | `#18181B` | `#E4E4E7` | `#A1A1AA` |
| **Paper / Ink** | `#F4F4F5` | `#111113` | `#52525B` |
| **Obsidian / Signal Red** | `#0D0D0F` | `#D71921` | `#F5F5F7` |

## 3. Dot-Matrix Typography

`DotMatrixRenderer` draws numerals directly onto a tight-fit `Bitmap` (`ARGB_8888`):
- **Glyph Grid:** 5 columns × 7 rows per digit (`0`–`9`).
- **Dot Geometry:** Anti-aliased circles (`Paint.ANTI_ALIAS_FLAG = true`), diameter ~72–78% of cell pitch.
- **Scaling:** `1–2` digits render at full hero scale; `3–4+` digits scale dot pitch proportionally to prevent clipping.

## 4. Responsive Widget Layout

- **Corners & Padding:** `24dp` corner fallback on `API 26–30`; aligned with `system_app_widget_background_radius` on `API 31+`; `12dp–16dp` internal safe padding.

| Bucket | Approx Size | Layout |
| :--- | :--- | :--- |
| **Compact (`1x1`)** | ~`70x70dp`–`110x110dp` | Centered counter only (label hidden to preserve numeral legibility). |
| **Wide (`2x1`)** | ~`140x70dp`+ | Counter + optional single-line uppercase monospace label (`maxLines = 1`). |
| **Square (`2x2`)** | ~`140x140dp`+ | Centered large counter + optional label + minimal Daily completion dot. |
| **Large (`4x2`)** | ~`280x140dp`+ | Expanded counter scale + optional label + subtle Daily status indicator. |

## 5. Companion App Screens (Compose)

1. **Trackers Home:** List/grid of trackers with dot-matrix count previews, mode badge (`DAILY` / `FREQ`), `+ New Tracker`, and `requestPinAppWidget` (`API 26+`) shortcut.
2. **Tracker Detail & History:** Large counter view, rename, manual count edit, mode toggle, Undo, Reset (with confirmation), and reverse-chronological history log.
3. **Widget Configuration (`APPWIDGET_CONFIGURE`):** Live widget preview, tracker selector/creator, `Show Label` toggle, and color preset picker.

## 6. Accessibility

- **TalkBack:** Dynamic `contentDescription` on widgets (e.g., `"Workout, count 24, Daily mode. Double tap to increment."`).
- **Gesture Feedback:** Visual widget updates run on Tap 2 only so the launcher view tree is not disrupted mid-gesture.
