# Design Specification — Incrio

> [!NOTE]
> **Visual Reference Pending:** No reference image was supplied in the initial workspace or prompt. The tokens, proportions, and layout rules below capture the requested Nothing OS-inspired monochromatic dot-matrix direction. Once the primary reference image is added to `references/`, this document will be calibrated against it before Phase 1/Phase 3 UI implementation.

---

## 1. Visual Identity & Aesthetic Principles

- **Core Identity:** Minimal, monochromatic, utilitarian hardware-inspired UI — *Nothing OS-inspired* while maintaining an independent, clean geometric identity.
- **Restraint First:** No gradients, drop shadows, glossy highlights, progress rings, streaks flames, or decorative icons on the widget surface.
- **Typography-Led:** The dot-matrix counter numeral is the sole hero element of the widget.

---

## 2. Color System (Monochromatic Tokens & Presets)

### Companion App Palette (Dark-First Monochromatic)
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `BackgroundPrimary` | `#0A0A0B` | Main app canvas |
| `SurfaceCard` | `#141416` | Tracker cards, sheets, history rows |
| `SurfaceElevated` | `#1E1E22` | Inputs, buttons, pressed states |
| `BorderSubtle` | `#2A2A2F` | 1dp hairline dividers / card outlines |
| `InkPrimary` | `#F5F5F7` | Primary text, active dot-matrix dots |
| `InkSecondary` | `#8E8E93` | Labels, timestamps, secondary metadata |
| `InkMuted` | `#3A3A40` | Inactive dot matrix cells (if subtle grid shown) |
| `AccentNegative` | `#FF453A` | Destructive actions only (Reset / Delete confirmation) |

### Widget Color Presets (Customizable Per Widget)
MVP provides curated, high-contrast presets (plus optional monochrome-dot accent) so every widget stays cohesive:
1. **Obsidian / Chalk (Default):** Background `#0D0D0F`, Active Dots `#F5F5F7`, Label `#8E8E93`
2. **Void / Pure White:** Background `#000000`, Active Dots `#FFFFFF`, Label `#A1A1AA`
3. **Graphite / Silver:** Background `#18181B`, Active Dots `#E4E4E7`, Label `#A1A1AA`
4. **Paper / Ink (Light Monochrome):** Background `#F4F4F5`, Active Dots `#111113`, Label `#52525B`
5. **Obsidian / Signal Red (Minimal Accent):** Background `#0D0D0F`, Active Dots `#D71921`, Label `#F5F5F7`

*(Final preset set will be refined once `references/` images are reviewed.)*

---

## 3. Dot-Matrix Numerical Typography

Because `RemoteViews` cannot reliably load custom TTF fonts, counter numerals are rendered by `DotMatrixRenderer` onto an exact-fit `Bitmap`:

- **Glyph Matrix:** 5 columns × 7 rows per digit (`0`–`9`), plus optional 3×7 or 5×7 separators if needed.
- **Dot Geometry:** Circular dots (`Canvas.drawCircle`), diameter ~72–78% of cell pitch for crisp optical separation without blurring at small widget sizes.
- **Anti-Aliasing:** Enabled (`Paint.ANTI_ALIAS_FLAG = true`) at target pixel density; rendered into `ARGB_8888` only for the tight bounding box of the numeral (keeping bitmap footprint tiny, typically < 100 KB).
- **Scaling & Digit Budget:**
  - `1`–`2` digits: Large centered hero scale.
  - `3`–`4` digits: Dynamically scaled dot pitch to fit horizontally with uniform outer padding; never clips or wraps.
- **Optional Inactive Matrix Grid:** Pending reference image inspection — either pure active dots on near-black background (highest contrast, cleanest) or ultra-subtle `#1C1C20` inactive matrix dots.

---

## 4. Widget Anatomy & Responsive Sizes

- **Corner Radius:** Rounded card (`24dp` fallback on API 26–30; aligned with `system_app_widget_background_radius` on API 31+).
- **Padding:** Generous internal safe padding (`12dp`–`16dp` depending on size bucket) so dots never crowd rounded corners.

### Size Buckets (`SizeMode.Responsive`)
| Bucket | Approx Grid | Layout Behavior |
| :--- | :--- | :--- |
| **Compact (`1x1`)** | ~`70dp x 70dp` – `110dp x 110dp` | Centered dot-matrix counter only. Label automatically suppressed if height/width cannot comfortably hold both without shrinking digits below legible size. |
| **Wide (`2x1`)** | ~`140dp x 70dp`+ | Horizontal or tight vertical stack: dot-matrix counter + optional single-line uppercase monospace label (`maxLines = 1`, `ellipsize = End`). |
| **Square (`2x2`)** | ~`140dp x 140dp`+ | Centered large dot-matrix counter; optional label pinned cleanly top-left or bottom-center; optional minimal 4dp dot indicator when Daily mode is completed today. |
| **Large (`4x2`)** | ~`280dp x 140dp`+ | Expanded dot-matrix scale with balanced whitespace; optional label + subtle Daily status badge (`DONE` / `READY` or minimal dot). |

---

## 5. Companion App Screens (Jetpack Compose)

Minimal 3-screen + modal sheet structure:
1. **Home / Trackers Screen**
   - Clean list/grid of all trackers showing dot-matrix preview count, name, mode badge (`DAILY` / `FREQ`), and quick actions (`+1` / `Undo` / `Configure` or open detail).
   - Top bar: App title (`INCRIO`) in clean monospace/sans + `+ New Tracker` action.
   - Empty state: Minimal prompt to create first tracker + one-tap "Pin Widget" helper (using `AppWidgetManager.requestPinAppWidget` on API 26+).
2. **Tracker Detail & History Screen**
   - Large dot-matrix counter display.
   - Direct controls: **Edit Name**, **Edit Count**, **Mode Toggle** (Daily / Frequency), **Undo Last**, **Reset to 0** (with confirmation dialog).
   - **Activity History** list: Chronological reverse-sorted log (`+1`, `UNDO`, `RESET`, `EDITED`) with local date & time.
3. **Widget Configuration Activity (`APPWIDGET_CONFIGURE`)**
   - Shown when adding a new widget (or tapping a widget config shortcut from the app).
   - Live widget preview card at top.
   - Controls: Select existing tracker or create new tracker inline, toggle **Show Label**, choose **Color Preset**, and **Done / Place Widget**.

---

## 6. Accessibility & Interaction Feedback

- **TalkBack:** Widget root sets `contentDescription` dynamically: e.g., `"Water, count 4, Frequency mode. Double tap to increment."` or `"Reading, count 12, completed today."`
- **Tap Feedback:** On the companion app, tactile/visual feedback is immediate; on the home-screen widget, visual update occurs cleanly upon confirmed double-tap (Tap 2) so launcher view hierarchy isn't disrupted mid-gesture.
