# Architecture — Incrio

This document defines the technical architecture for Incrio (`com.incrio.app`), documents Android home-screen widget constraints verified against official Android documentation, records key architectural trade-offs, and defines the minimal Technical Proof of Concept (PoC).

---

## 1. High-Level Architecture

Incrio uses a clean **single-module (`:app`), layered MVVM architecture** to keep MVP velocity high without premature Gradle module overhead:

```
┌────────────────────────────────────────────────────────────────────┐
│                        Presentation Layer                          │
│  ┌──────────────────────────────┐  ┌────────────────────────────┐  │
│  │   Jetpack Compose UI (App)   │  │ Jetpack Glance (AppWidget) │  │
│  │  Screens + ViewModels (UDF)  │  │  Receiver + ActionCallback │  │
│  └──────────────┬───────────────┘  └─────────────┬──────────────┘  │
└─────────────────┼────────────────────────────────┼─────────────────┘
                  │                                │
                  ▼                                ▼
┌────────────────────────────────────────────────────────────────────┐
│                          Domain Layer                              │
│   IncrementUseCase · UndoUseCase · ResetUseCase · DailyRulePolicy  │
│   DoubleTapDetector (pure Kotlin timing logic)                     │
│   DotMatrixRenderer (Canvas -> downsampled Bitmap)                 │
└─────────────────────────────────┬──────────────────────────────────┘
                                  │
                                  ▼
┌────────────────────────────────────────────────────────────────────┐
│                           Data Layer                               │
│  ┌──────────────────────────────┐  ┌────────────────────────────┐  │
│  │     Room (Single Source      │  │   DataStore (Preferences)  │  │
│  │     of Truth: Trackers,      │  │  App prefs + fast per-     │  │
│  │     History, WidgetBindings) │  │  widget tap timestamp      │  │
│  └──────────────────────────────┘  └────────────────────────────┘  │
└────────────────────────────────────────────────────────────────────┘
```

### Key Architectural Decisions & Trade-Offs

1. **Single `:app` Module vs Multi-Module**
   - *Decision:* Start with a single `:app` module organized cleanly by package (`ui/`, `widget/`, `domain/`, `data/`).
   - *Trade-Off:* Faster build times and simpler Gradle/DI wiring for MVP; package boundaries keep future extraction into `:core:data` or `:feature:widget` straightforward if the app grows.
2. **Manual Constructor Injection / AppContainer vs Hilt**
   - *Decision:* Evaluate lightweight manual `AppContainer` (attached to `Application`) vs Hilt. For MVP with ~3 Room DAOs, 1 DataStore, and 3–4 ViewModels, an explicit `AppContainer` avoids annotation-processor/KSP complexity in `ActionCallback` and `GlanceAppWidget` while remaining 100% testable via interface-backed repositories. (Can introduce Hilt only if dependency graph complexity warrants it.)
3. **Room as Single Source of Truth + DataStore for Tap/UI Preferences**
   - *Decision:* Room stores relational, transactional domain data (`TrackerEntity`, `ActivityEventEntity`, `WidgetBindingEntity`). Jetpack DataStore (Preferences) stores lightweight key-value state (global preferences such as default double-tap window if exposed, plus fast per-widget tap tracking).
   - *Why:* Incrementing a counter and logging an `ActivityEvent` (plus checking Daily mode's `lastIncrementLocalDate`) **must** be atomic (`@Transaction`), which Room guarantees and DataStore alone cannot provide relationally with queryable history.

---

## 2. Data Model (Proposed MVP Schema)

### Room Entities

1. **`TrackerEntity`** (`trackers`)
   - `id: Long` (PK, auto-generated)
   - `name: String`
   - `mode: CountingMode` (`DAILY` | `FREQUENCY`)
   - `count: Int` (invariant: `>= 0`)
   - `lastIncrementLocalDate: String?` (`ISO-8601 YYYY-MM-DD` for fast Daily-mode gate)
   - `createdAtEpochMs: Long`
   - `updatedAtEpochMs: Long`
   - `sortOrder: Int`

2. **`ActivityEventEntity`** (`activity_events`)
   - `id: Long` (PK, auto-generated)
   - `trackerId: Long` (FK -> `TrackerEntity.id`, `ON DELETE CASCADE`, indexed)
   - `type: EventType` (`INCREMENT` | `UNDO` | `RESET` | `MANUAL_EDIT`)
   - `delta: Int` (e.g., `+1`, `-1`, `-12`, `+5`)
   - `valueAfter: Int`
   - `localDate: String` (`ISO-8601 YYYY-MM-DD` in device local zone at event time)
   - `zoneId: String` (e.g., `Asia/Karachi`)
   - `occurredAtEpochMs: Long`
   - `sourceWidgetId: Int?` (nullable `appWidgetId` for events triggered from a widget)

3. **`WidgetBindingEntity`** (`widget_bindings`)
   - `appWidgetId: Int` (PK — Android's `AppWidgetManager` ID)
   - `trackerId: Long` (FK -> `TrackerEntity.id`, `ON DELETE CASCADE`, indexed)
   - `themeId: String` (curated color preset ID, e.g., `obsidian_chalk`)
   - `showLabel: Boolean`
   - `createdAtEpochMs: Long`

### Widget Lifecycle Synchronization
- **`APPWIDGET_CONFIGURE` Activity:** Sets initial result to `Activity.RESULT_CANCELED`, extracts `EXTRA_APPWIDGET_ID`, lets the user create or pick a tracker and customize color/label, writes `WidgetBindingEntity` to Room, explicitly calls `IncrioWidget().update(context, glanceId)`, and finishes with `Activity.RESULT_OK`.
- **`GlanceAppWidgetReceiver.onDeleted()`:** Deletes corresponding `WidgetBindingEntity` rows for removed `appWidgetIds` and cleans up their tap timestamps in DataStore (keeping the underlying `TrackerEntity` and history intact in the companion app unless the user deletes the tracker).

---

## 3. Android Widget Limitations & Technical Analysis

Android home-screen widgets run inside the **launcher process** via `RemoteViews` rather than inside Incrio's own process. Official Android documentation imposes hard constraints that directly shape our design:

### 3.1 Double-Tap Detection (`RemoteViews` has no touch/gesture listeners)
- **Platform Limitation:** `RemoteViews` does **not** support `OnTouchListener`, `GestureDetector`, or native double-tap / swipe / long-press callbacks. Interactive elements only support discrete `PendingIntent` clicks (`GlanceModifier.clickable(actionRunCallback<...>())`).
- **Our Approach:**
  - Each tap invokes a lightweight `ActionCallback.onAction(context, glanceId, parameters)`.
  - A pure-Kotlin `DoubleTapDetector` compares the current monotonic timestamp (`SystemClock.elapsedRealtime()`) against the last recorded tap timestamp for that `appWidgetId` (stored atomically in a fast in-memory `ConcurrentHashMap` backed by DataStore for process-death survival, with a reboot-safe check so `elapsedRealtime` resets after device reboot don't cause false positives).
  - If `0 <= (now - lastTap) <= doubleTapWindowMs` (target default: **450 ms**), it registers a **confirmed double-tap**, clears `lastTap`, executes the transactional `IncrementUseCase`, and calls `IncrioWidget().update(context, glanceId)`.
  - Otherwise, it records `lastTap = now` and exits **without** triggering `widget.update()`.
- **Why NO widget re-render on Tap 1 (Critical Trade-Off):**
  - Calling `AppWidgetManager.updateAppWidget()` / `GlanceAppWidget.update()` on Tap 1 forces the launcher to inflate/replace the `RemoteViews` hierarchy *while* the user's finger is coming down for Tap 2. On several launchers, replacing the view mid-gesture can drop or cancel Tap 2.
  - Skipping UI re-render on Tap 1 maximizes double-tap reliability and eliminates unnecessary IPC overhead.
- **Cold-Start Latency Risk:**
  - If Android killed the app process, Tap 1 triggers cold process startup before `onAction()` executes. `elapsedRealtime()` inside `onAction()` reflects *broadcast delivery* time rather than physical touch time.
  - *Mitigation:* Keep `Application.onCreate()` ultra-lightweight (lazy Room initialization; read/write tap state via fast memory/DataStore path first), and validate real cold-start behavior in the Phase 1 PoC (checking whether 450 ms vs 550 ms yields the best false-positive vs miss rate).

### 3.2 Dot-Matrix Custom Typography (`RemoteViews` Typeface Restriction)
- **Platform Limitation:** `RemoteViews` `TextView` only exposes `@RemotableViewMethod` calls (`setTypeface()` is not supported remotely), and XML `res/font` loading inside `RemoteViews` across launchers and API 26–35 is inconsistent or ignored. Glance `Text` supports system `FontFamily` values (`Monospace`, `SansSerif`, etc.) reliably, not arbitrary dot-matrix TTF fonts.
- **Decision (Hybrid Rendering):**
  - **Counter Digits:** Render programmatically onto an Android `Bitmap` via `Canvas` (`DotMatrixRenderer`) using circular dot matrices on a crisp grid, displayed in Glance via `Image(provider = ImageProvider(bitmap))`.
  - **Optional Activity Label:** Render via Glance `Text` using `FontFamily.Monospace` (uppercase/clean tracking style) for sharp system scaling, minimal memory overhead, and native accessibility.
- **Bitmap Memory Budget Guard:**
  - Android enforces a strict `RemoteViews` total bitmap memory cap of `6 * screenWidth * screenHeight` bytes (and throws `IllegalArgumentException` on newer APIs / `TransactionTooLargeException` on binder IPC overflow).
  - *Mitigation:* Size the rendered digit `Bitmap` strictly to the active `SizeMode.Responsive` bucket's pixel dimensions (capped at reasonable density, never oversized), recycle/reuse off-screen buffers safely during generation, and generate the bitmap **once** per `provideGlance` pass rather than duplicating across size branches.

### 3.3 Resizable Widgets (`SizeMode.Responsive`)
- **Decision:** Use `GlanceAppWidget.sizeMode = SizeMode.Responsive(setOf(...))` with explicit `DpSize` breakpoints (e.g., `1x1`, `2x1`, `2x2`, `4x2`) instead of `SizeMode.Exact`.
- **Why:** `SizeMode.Exact` re-invokes `provideContent` for arbitrary pixel resize deltas and increases IPC complexity; `SizeMode.Responsive` lets the launcher switch cleanly across curated layouts while keeping `DotMatrixRenderer` sizing deterministic.

### 3.4 Rounded Corners & Launcher Compatibility (`API 26` – `API 35+`)
- **API 31+ (Android 12+):** Launchers enforce system widget rounding; layouts should honor `system_app_widget_background_radius` / Glance `cornerRadius` and respect launcher padding conventions.
- **API 26–30:** Use explicit rounded-rectangle background shapes (via Glance `cornerRadius` / XML shape drawable) so the near-black card maintains consistent rounded geometry across older launchers.

### 3.5 Daily Mode Calendar Boundary
- **Decision:** Store both `occurredAtEpochMs` and `localDate` (`YYYY-MM-DD`). Daily mode blocks a second increment when `tracker.lastIncrementLocalDate == LocalDate.now(ZoneId.systemDefault()).toString()`.
- **Trade-Off:** Does not require exact midnight alarms (`AlarmManager`). If the widget displays an optional subtle "done today" indicator, a lightweight `ACTION_DATE_CHANGED` / `ACTION_TIMEZONE_CHANGED` broadcast or `WorkManager` daily refresh can re-render widgets on day rollover without background polling.

---

## 4. Minimal Technical Proof of Concept (PoC) Definition

Before building Room schemas, history screens, or multi-theme customization, Phase 1 implements a narrow, throwaway-safe PoC inside `:app` to de-risk the two highest-risk unknowns: **double-tap reliability** and **dot-matrix bitmap rendering across launchers**.

### PoC Scope
1. One `GlanceAppWidget` (`IncrioPocWidget`) + `GlanceAppWidgetReceiver` with `SizeMode.Responsive` (`1x1`, `2x1`, `2x2`).
2. `DotMatrixRenderer`: pure Kotlin/Android `Canvas` renderer generating a crisp dot-matrix `Bitmap` for integers (`0`–`999`) sized to the widget bucket.
3. `PocIncrementAction : ActionCallback` backed by a simple DataStore integer counter and `DoubleTapDetector` (`450 ms` default window).
4. Optional minimal `Text` label (`"FOCUS"`) toggleable via hardcoded boolean.
5. Minimal launcher `MainActivity` displaying the current count and a button to reset or test `requestPinAppWidget()` (API 26+).

### PoC Verification Matrix (Pass Criteria)
- **Rapid double-tap (20 trials, warm process):** >= 19/20 increments succeed cleanly (+1 per double-tap).
- **Single accidental taps (20 trials, >= 1s apart):** 0/20 increments occur.
- **Triple/quadruple burst taps:** Never double-counts accidentally from a single double-tap gesture (timestamp resets cleanly after a confirmed double-tap).
- **Cold-start double-tap (force-stop app, then double-tap widget, 10 trials):** Document observed success rate and whether window needs tuning (e.g., 450 ms -> 550 ms).
- **Resize & Memory:** Resize widget across `1x1`, `2x1`, and `2x2` on emulator/device with zero `TransactionTooLargeException` or clipped digits.
