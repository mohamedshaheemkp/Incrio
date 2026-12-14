# Requirements — Incrio

**Application Name:** Incrio (`com.incrio.app`)  
**Platform:** Android (`minSdk = 26` / Android 8.0 Oreo; target latest stable Android SDK)  
**Model:** 100% Offline-First, Local Persistent Storage

---

## 1. Product Vision

Incrio is a minimal, distraction-free Android home-screen widget application for tracking personal activities and habits. Users place one or more independent counter widgets on their home screen and **double-tap** a widget to increment its counter, avoiding accidental single-tap increments while keeping friction near zero.

---

## 2. User Roles & Core Flows

- **Single Local User:** No accounts, sign-in, or cloud sync in MVP.
- **Primary Flow (Home Screen):** User places a widget -> configures tracker name, counting mode (Daily or Frequency), and visual appearance -> double-taps widget on the home screen -> counter increments and persists locally.
- **Secondary Flow (Companion App):** User opens Incrio to view all trackers, inspect activity history, undo an accidental increment, reset or manually edit a counter value, edit tracker names/themes, or pin a new widget.

---

## 3. Functional Requirements (MVP)

| ID | Requirement | Specification & Acceptance Behavior |
| :--- | :--- | :--- |
| **FR-1** | **Custom Activity Trackers** | Users can create, rename, and delete custom activity trackers (e.g., "Water", "Pushups", "Reading"). Tracker names support concise labels suitable for widget display. |
| **FR-2** | **Double-Tap to Increment** | Tapping a widget once does **not** increment the counter. Two consecutive taps within a calibrated double-tap window (target default: ~450 ms, validated in PoC) increment the counter by `1`. |
| **FR-3** | **Daily Mode** | A tracker configured in **Daily** mode allows at most **one increment per calendar day** in the device's current local timezone (`LocalDate`). Additional double-taps on the same calendar day do not increment the counter and do not corrupt history. |
| **FR-4** | **Frequency Mode** | A tracker configured in **Frequency** mode allows **unlimited increments** per day; every valid double-tap increments the counter by `1`. |
| **FR-5** | **Multiple Independent Widgets** | Users can place multiple widgets on the home screen. Each placed widget (`appWidgetId`) has its own independent configuration (bound tracker, color preset, label visibility) and updates independently. |
| **FR-6** | **Editable Names & Counter Values** | Inside the companion app, users can rename any tracker and manually adjust its counter value (non-negative integers, e.g., `0` to `9999+`) to fix mistakes or migrate existing counts. Manual edits are recorded in activity history. |
| **FR-7** | **Undo & Reset Functionality** | Users can **Undo** the most recent increment (or restore from the latest decrement/undo action safely without going below `0`) and **Reset** a tracker's counter back to `0` (with confirmation in the UI to prevent accidental data loss). |
| **FR-8** | **Activity History** | Every state-changing action (increment, undo, reset, manual edit) is persisted with a timestamp (`epochMillis`), local calendar date (`YYYY-MM-DD`), timezone ID, action type, and delta/resulting value. Users can inspect a tracker's chronological history inside the companion app. |
| **FR-9** | **Persistent Local Storage** | All trackers, counter values, widget bindings, visual preferences, and activity history survive app restarts, process death, and device reboots with zero network connectivity. |
| **FR-10** | **Customizable Widget Colors & Label Visibility** | Per-widget customization for curated monochromatic/high-contrast color themes (background + dot/ink color) and toggling the activity label on or off (`showLabel: Boolean`). |
| **FR-11** | **Resizable Widgets** | Widgets adapt cleanly across launcher grid sizes (e.g., `1x1`, `2x1`, `2x2`, `4x2`) without clipped digits, distorted dot-matrix geometry, or overflowing text. |

---

## 4. Non-Functional Requirements

| ID | Category | Requirement |
| :--- | :--- | :--- |
| **NFR-1** | **Offline-First & Privacy** | Zero network calls; do **not** declare `android.permission.INTERNET` in the MVP manifest. All data stays on-device. |
| **NFR-2** | **Platform Support** | `minSdk = 26` (Android 8.0) through current stable Android (`compileSdk` / `targetSdk` 35+). |
| **NFR-3** | **Battery & Background Impact** | Strictly event-driven (`ActionCallback` on tap, `AppWidgetProvider` lifecycle, user actions in app). No background polling services or wake locks. |
| **NFR-4** | **IPC & Memory Safety** | Widget `RemoteViews` bitmap payloads must remain well under Android's `6 * width * height` byte limit and avoid `TransactionTooLargeException`. |
| **NFR-5** | **Data Integrity** | Counter increments, Daily-mode uniqueness checks, and history inserts must execute atomically in a single Room database transaction. |
| **NFR-6** | **Accessibility** | Interactive widget surfaces and companion app controls provide meaningful TalkBack content descriptions (tracker name, current count, mode status, and action hint). |

---

## 5. Out of Scope for MVP

- Cloud backup, user accounts, or cross-device synchronization.
- Home-screen swipe/long-press gestures inside widgets (unsupported by Android `RemoteViews`).
- Scheduled reminders/notifications, home-screen charts/heatmaps inside the widget itself, or Wear OS companion app.
- Automated CSV/JSON export (candidate for post-MVP).

---

## 6. Open Questions for Calibration

1. **Primary Visual Reference:** Waiting for the reference image to be placed in `references/` to lock exact dot-matrix proportions, corner radius feel, and label placement.
2. **Daily Mode Reset Behavior:** Confirm whether Daily mode represents a **cumulative streak/total of days completed** (e.g., increments `0 -> 1 -> 2` across consecutive/distinct days, capped at +1 per day — standard for a "counter" widget) rather than resetting to `0` at midnight. Current specification assumes a **cumulative total capped at +1 per calendar day**; manual reset sets it to `0`.
