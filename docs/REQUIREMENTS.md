# Requirements — Incrio

- **Package:** `com.incrio.app`
- **Platform:** Android (`minSdk = 26`, target latest stable SDK)
- **Storage:** 100% offline-first, local persistence only

## 1. Core Concept

Incrio is a minimal Android home-screen widget app for tracking activities without distraction. Users place independent counter widgets on their home screen and **double-tap** a widget to increment it, preventing accidental single-tap changes.

## 2. Functional Requirements (MVP)

| ID | Requirement | Behavior |
| :--- | :--- | :--- |
| **FR-1** | Custom trackers | Create, rename, and delete custom activity trackers (e.g., "Workout", "Reading"). |
| **FR-2** | Double-tap increment | Single taps do not increment. Two taps within the calibrated double-tap window (~450 ms target, validated in PoC) increment by `1`. |
| **FR-3** | Daily mode | Maximum **1 increment per calendar day** (`LocalDate` in current device timezone). Extra double-taps on the same day are ignored. |
| **FR-4** | Frequency mode | Unlimited increments per day; each valid double-tap adds `1`. |
| **FR-5** | Multiple independent widgets | Each placed widget (`appWidgetId`) holds its own tracker binding, color preset, and label visibility. |
| **FR-6** | Editable names & values | Rename trackers and manually edit counter values (`>= 0`) in the app; edits are logged in history. |
| **FR-7** | Undo & reset | Undo the latest increment (never below `0`) and reset any counter to `0` with UI confirmation. |
| **FR-8** | Activity history | Persist timestamp (`epochMillis`), local date (`YYYY-MM-DD`), timezone ID, action type, delta, and resulting value for every change. |
| **FR-9** | Persistent local storage | Trackers, bindings, preferences, and history survive app restarts, process death, and device reboots. |
| **FR-10** | Widget customization | Per-widget color preset selection and activity label visibility toggle (`showLabel`). |
| **FR-11** | Resizable widgets | Clean adaptation across launcher grid sizes (`1x1`, `2x1`, `2x2`, `4x2`) without clipped digits. |

## 3. Non-Functional Requirements

| ID | Category | Requirement |
| :--- | :--- | :--- |
| **NFR-1** | Privacy & offline | Zero network calls; no `android.permission.INTERNET` in MVP. |
| **NFR-2** | Compatibility | Android 8.0 (`API 26`) through current stable Android (`API 35+`). |
| **NFR-3** | Battery | Strictly event-driven (`ActionCallback`, widget lifecycle, user actions). No background polling. |
| **NFR-4** | IPC memory safety | `RemoteViews` bitmap payloads stay well under `6 * width * height` bytes to avoid `TransactionTooLargeException`. |
| **NFR-5** | Data integrity | Counter updates, Daily-mode checks, and history inserts run atomically in one Room transaction. |
| **NFR-6** | Accessibility | Meaningful TalkBack `contentDescription` on widgets and app controls. |

## 4. Out of Scope (MVP)

- Accounts, cloud sync, or backup.
- Widget swipe or long-press gestures (unsupported by `RemoteViews`).
- Notifications, home-screen charts, Wear OS, or CSV/JSON export.

## 5. Open Calibration Items

1. **Visual Reference Alignment:** Calibrate exact proportions and dot spacing against the screenshots in `references/` before Phase 3/4 UI styling.
2. **Daily Mode Rollover:** Assumes a cumulative counter capped at `+1` per local calendar day (resetting only on manual reset).
