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
| **Phase 1** | Double-tap & dot-matrix PoC | Multi-widget isolation, 13/14 manual checks, lifecycle hardened, latency profiled | **Done** |
| **Phase 2** | Minimal Room & domain core | Unused deps pruned; Room + migration + pure domain & androidTest pass; R8 metrics logged | **Done** |
| **Phase 3** | Multi-widget & config | `APPWIDGET_CONFIGURE`, Daily mode UI state, color presets, reboot persistence | **Code done (device verify pending)** |
| **Phase 4** | Compose companion app | All `FR-1`–`FR-11` usable offline; app edits sync to affected widgets | **Done** |
| **Phase 5** | Testing & release build | Unit + instrumented tests pass; R8 release APK verified; smoke checklist 100% | **Code done (device verify pending)** |

---

## Phase 0: Environment Setup & Project Initialization
- **Deliverables:** JDK 17, Android SDK 35 (`platform-tools`, `build-tools`), Gradle Kotlin DSL + Version Catalog (`minSdk = 26`), `IncrioApplication`, `MainActivity` shell, baseline test.

## Phase 1: Technical Proof of Concept (PoC)
- **Deliverables:** `DotMatrixRenderer`, `DoubleTapDetector`, `WidgetStateRegistry`, `IncrioPocWidget` (`SizeMode.Responsive`), per-`appWidgetId` state isolation, and latency profiling.

## Phase 2: Minimal Persistence & Domain Core
- **Deliverables:**
  - Prune verified unused dependencies (`glance-material3`) and benchmark renderer/cache bounds.
  - `IncrioDatabase` (`exportSchema = true`) with `TrackerEntity`, `ActivityEventEntity`, `WidgetBindingEntity`, and DAOs.
  - `AppPreferencesStore` (DataStore for app preferences only — zero duplicate tracker/widget state).
  - `Phase1DataMigrator` preserving existing Phase 1 `incrio_poc` widget data cleanly into Room.
  - Concrete `TrackerRepository` + pure-Kotlin `DailyModePolicy` and domain invariants (no `*UseCase` / DI framework overhead, no background polling/alarms).
- **Acceptance:**
  - All pure domain, migration, and `DoubleTapDetector` / `DotMatrixGlyphs` JVM unit tests pass 100%.
  - Affected widgets update independently with zero cross-widget recomposition and preserved state across restarts/resizing.
  - Before/after APK size, memory (`dumpsys meminfo`), and latency metrics recorded in [PROGRESS.md](PROGRESS.md).

## Phase 3: Widget Feature Complete
- **Deliverables:** Production `IncrioWidget` + `IncrioWidgetReceiver`, `WidgetConfigurationActivity` (`APPWIDGET_CONFIGURE`), color presets, Daily mode completion indicator, and clean `onDeleted()` unbinding.
- **Acceptance:** 3+ independent widgets (Daily & Frequency, distinct themes, label on/off) persist across reboot; canceling config leaves no orphan rows; removing a widget preserves tracker history.

## Phase 4: Companion App UI (Jetpack Compose)
- **Deliverables:** Monochromatic Compose theme, Trackers Home screen, Tracker Detail & History screen (rename, manual count edit, mode toggle, Undo, Reset with confirmation), and targeted widget sync.
- **Acceptance:** Full offline `FR-1`–`FR-11` coverage with zero `INTERNET` permission; edits refresh only affected widgets; ViewModel unit tests pass.

## Phase 5: Hardening, Testing & Release Readiness
- **Deliverables:** Instrumented Room & Compose UI tests (`androidTest`), TalkBack accessibility pass, R8 release verification (`minifyEnabled = true`), and final docs polish.
- **Acceptance:** Unit + instrumented tests pass 100%; `assembleRelease` succeeds with R8 enabled; full fresh-install smoke checklist passes.
