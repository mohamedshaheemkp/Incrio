# Roadmap — Incrio

Development runs **one phase at a time**. Each phase requires updating [PROGRESS.md](PROGRESS.md) and explicit user approval before advancing.

```mermaid
flowchart LR
    P0["Phase 0: Env & Setup"] --> P1["Phase 1: Widget PoC"]
    P1 --> P2["Phase 2: Room & Domain"]
    P2 --> P3["Phase 3: Full Widgets"]
    P3 --> P4["Phase 4: Compose App UI"]
    P4 --> P5["Phase 5: Hardening & Release"]
```

| Phase | Focus | Key Acceptance Criteria | Status |
| :--- | :--- | :--- | :--- |
| **Phase 0** | Toolchain & Gradle shell | `./gradlew assembleDebug` and `testDebugUnitTest` pass; clean Git baseline | **Done** |
| **Phase 1** | Double-tap & dot-matrix PoC | >= 19/20 warm double-taps, 0/20 single taps, cold-start calibrated, 0 IPC errors | Pending |
| **Phase 2** | Room DB & domain rules | Daily/Frequency/Undo/Reset/Edit tests pass 100%; schema exported | Pending |
| **Phase 3** | Multi-widget & config | 3+ independent widgets persist across reboot; clean config cancel & delete | Pending |
| **Phase 4** | Compose companion app | All `FR-1`–`FR-11` usable offline; app edits sync to widgets < 1s | Pending |
| **Phase 5** | Testing & release build | Unit + instrumented tests pass; R8 release APK verified; smoke checklist 100% | Pending |

---

## Phase 0: Environment Setup & Project Initialization
- **Deliverables:** JDK 17, Android SDK (`platform-tools`, `build-tools`, `platforms;android-35`), `JAVA_HOME` / `ANDROID_HOME`, Gradle Kotlin DSL + Version Catalog (`minSdk = 26`), `IncrioApplication`, `MainActivity` shell, baseline unit test.
- **Acceptance:** `assembleDebug` and `testDebugUnitTest` exit `0`; no ignored build outputs tracked in Git.

## Phase 1: Technical Proof of Concept (PoC)
- **Deliverables:** `DotMatrixRenderer` (`0`–`999`), `DoubleTapDetector` + unit tests, `IncrioPocWidget` (`SizeMode.Responsive`), DataStore counter, `requestPinAppWidget` test trigger.
- **Acceptance:**
  - 100% pass on `DoubleTapDetector` unit tests.
  - Physical device validation: >= 19/20 warm double-taps increment, 0/20 isolated single taps increment, 10 cold-start trials documented (`450–550 ms` calibration), zero `TransactionTooLargeException` across `1x1` / `2x1` / `2x2`.
  - Visual alignment against `references/` documented in [DESIGN.md](DESIGN.md).

## Phase 2: Persistence & Domain Core
- **Deliverables:** `IncrioDatabase` (`TrackerEntity`, `ActivityEventEntity`, `WidgetBindingEntity`), `TrackerRepository` (`@Transaction` operations), `DailyModePolicy`, unit tests.
- **Acceptance:** `exportSchema = true` enabled; 100% unit test pass rate covering Daily calendar boundaries, Frequency mode, non-negative Undo, Reset, and Manual Edit history logging.

## Phase 3: Widget Feature Complete
- **Deliverables:** `IncrioWidget` + `IncrioWidgetReceiver`, `WidgetConfigurationActivity` (`APPWIDGET_CONFIGURE`), multi-widget sync on edits, `onDeleted()` cleanup, `ACTION_DATE_CHANGED` / `ACTION_TIMEZONE_CHANGED` refresh.
- **Acceptance:** 3+ independent widgets survive process death and reboot; canceling configuration leaves no orphan rows; deleting a widget removes its binding without deleting tracker history.

## Phase 4: Companion App UI (Jetpack Compose)
- **Deliverables:** Monochromatic Compose theme, Trackers Home screen (create + pin widget), Tracker Detail & History screen (rename, edit count, mode switch, undo, reset with confirmation), instant widget sync.
- **Acceptance:** Full offline coverage of `FR-1`–`FR-11` with no `INTERNET` permission; app edits update bound widgets in < 1s; ViewModel unit tests pass.

## Phase 5: Hardening, Testing & Release Readiness
- **Deliverables:** Instrumented Room & Compose UI tests (`androidTest`), TalkBack accessibility pass (>= 48dp targets in app), R8 release verification (`minifyEnabled = true`), final docs polish.
- **Acceptance:** `testDebugUnitTest` and `connectedDebugAndroidTest` pass 100%; `assembleRelease` succeeds with zero R8 reflection issues; full fresh-install smoke checklist passes.
