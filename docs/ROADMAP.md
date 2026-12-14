# Roadmap — Incrio

Development proceeds **strictly one phase at a time**. Each phase has measurable acceptance criteria and requires updating `docs/PROGRESS.md` plus explicit user approval before starting the next phase.

---

## Phase 0: Environment Setup & Project Initialization
**Goal:** Install missing Android toolchain dependencies (with user approval) and scaffold a clean, buildable Android Gradle project.

**Deliverables:**
- Approved installation of JDK 17, Android SDK (`platform-tools`, `build-tools`, Android SDK Platform API 35, Android Emulator/AVD if needed), and `ANDROID_HOME` / `JAVA_HOME` configuration.
- Gradle Kotlin DSL project with Version Catalog (`gradle/libs.versions.toml`), `minSdk = 26`, Kotlin, Compose, Glance, Room, and DataStore dependencies declared.
- Empty `MainActivity` shell + `IncrioApplication` (`com.incrio.app`) + base unit test setup.

**Measurable Acceptance Criteria:**
- `./gradlew assembleDebug` exits with code `0` and produces a valid debug APK.
- `./gradlew testDebugUnitTest` exits with code `0`.
- `git status` shows clean project structure with no ignored build artifacts tracked.

---

## Phase 1: Technical Proof of Concept (Widget Double-Tap & Dot-Matrix PoC)
**Goal:** Validate high-risk Android widget mechanics (double-tap detection via `ActionCallback`, programmatic dot-matrix `Bitmap` rendering, `SizeMode.Responsive`, and IPC memory limits) before building full persistence and UI.

**Deliverables:**
- `DotMatrixRenderer` generating crisp 5×7 dot-matrix `Bitmap` digits (`0`–`999`).
- `DoubleTapDetector` pure Kotlin timing component + unit tests.
- `PocGlanceWidget` + `PocGlanceReceiver` with `SizeMode.Responsive` (`1x1`, `2x1`, `2x2`) and DataStore-backed integer state.
- Minimal `MainActivity` button to test `AppWidgetManager.requestPinAppWidget` (API 26+) and reset count.

**Measurable Acceptance Criteria:**
- Unit tests cover `DoubleTapDetector` (boundary times, rapid bursts, reboot/clock edge cases) and pass 100%.
- Manual/device PoC verification on Android emulator or physical device:
  - >= 19/20 warm rapid double-taps increment by `1`.
  - 0/20 isolated single taps (> 1s apart) increment.
  - 10/10 cold-start double-taps (after process stop) documented with calibrated window (`450 ms`–`550 ms`).
  - Resizing across `1x1`, `2x1`, `2x2` renders cleanly with zero `TransactionTooLargeException` or `IllegalArgumentException` in Logcat.
- Reference image calibration (if `references/` image has been provided) documented in `docs/DESIGN.md`.

---

## Phase 2: Persistence & Domain Core
**Goal:** Implement offline-first Room database, domain use cases, Daily vs Frequency mode rules, and activity history logging.

**Deliverables:**
- Room database (`IncrioDatabase`) with `TrackerEntity`, `ActivityEventEntity`, `WidgetBindingEntity`, and DAOs.
- `TrackerRepository` implementing atomic `@Transaction` operations for increment, undo, reset, and manual edit.
- `DailyModePolicy` enforcing max 1 increment per local calendar day (`LocalDate`).
- Pure Kotlin & Room-backed unit tests (using Robolectric or in-memory Room if instrumented/JVM).

**Measurable Acceptance Criteria:**
- Room schema exports cleanly (`exportSchema = true`) for migration safety.
- Unit tests verify:
  - Daily mode blocks a second increment on the same `LocalDate` and allows increment on the next `LocalDate`.
  - Frequency mode permits unlimited increments.
  - Undo reverts the last increment accurately and never produces a negative count.
  - Reset zeroes count and appends a `RESET` event to history.
  - Manual edit updates count and logs delta in `ActivityEventEntity`.
- `./gradlew testDebugUnitTest` passes with 100% pass rate on all domain & repository tests.

---

## Phase 3: Widget Feature Complete
**Goal:** Connect Glance widgets to Room persistence, support multiple independent widgets, per-widget configuration, color presets, label visibility, and lifecycle cleanup.

**Deliverables:**
- Production `IncrioWidget` (`GlanceAppWidget`) and `IncrioWidgetReceiver`.
- `WidgetConfigurationActivity` (`APPWIDGET_CONFIGURE`) with live preview, tracker selection/creation, color theme picker, and `showLabel` toggle.
- Multi-widget state updates (all widgets bound to an edited tracker refresh automatically when edited from the app; widget deletion cleans up `WidgetBindingEntity` without deleting tracker history).
- Date-change refresh support (`ACTION_DATE_CHANGED` / `ACTION_TIMEZONE_CHANGED`) for Daily mode status indicator.

**Measurable Acceptance Criteria:**
- Placing 3+ widgets on the home screen bound to distinct trackers (mix of Daily and Frequency, distinct colors, label on/off) operates independently across process death and device reboot.
- Canceling `WidgetConfigurationActivity` leaves no orphan widget or orphan `WidgetBindingEntity`.
- Removing a widget deletes its `WidgetBindingEntity` row cleanly while preserving the `TrackerEntity` and history.
- Daily mode widget ignores double-tap after daily completion; Frequency mode widget increments without daily cap.

---

## Phase 4: Companion App UI (Jetpack Compose)
**Goal:** Build the minimal monochromatic companion app for managing trackers, editing values, inspecting history, undoing/resetting, and pinning widgets.

**Deliverables:**
- Compose UI theme matching `docs/DESIGN.md` tokens.
- **Trackers Home Screen:** List/cards of trackers, dot-matrix previews, create tracker flow, pin-widget action.
- **Tracker Detail & History Screen:** Rename tracker, manual count editor, mode switch, Undo last increment, Reset (with confirmation), chronological `ActivityEvent` history timeline.
- Sync trigger: any in-app change immediately calls `IncrioWidget().update(...)` for affected `GlanceId`s.

**Measurable Acceptance Criteria:**
- Every MVP functional requirement (`FR-1` through `FR-11`) is usable end-to-end offline with zero `INTERNET` permission in `AndroidManifest.xml`.
- Updating a tracker name, count, or resetting in-app updates all bound home-screen widgets within < 1 second.
- UI ViewModel state tests pass via `./gradlew testDebugUnitTest`.

---

## Phase 5: Hardening, Testing & Release Readiness
**Goal:** Verify reliability, accessibility, launcher compatibility, R8/ProGuard shrinking, and automated test coverage across the full app.

**Deliverables:**
- Instrumented Android tests (`androidTest`) for Room migrations/queries and Compose UI critical flows.
- TalkBack accessibility pass (widget + companion app content descriptions, touch targets >= 48dp in app).
- R8 release build verification (`minifyEnabled = true`) ensuring Room, Glance, and DataStore keep rules are intact.
- Final documentation & `README.md` polish.

**Measurable Acceptance Criteria:**
- `./gradlew testDebugUnitTest` and `./gradlew connectedDebugAndroidTest` pass 100%.
- `./gradlew assembleRelease` succeeds with R8 minification enabled and zero missing-class/reflection crashes at runtime.
- Fresh-install smoke checklist (create -> configure -> double-tap -> daily cap -> undo -> reset -> edit -> reboot persistence) passes 100%.
