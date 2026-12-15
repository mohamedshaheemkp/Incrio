# Progress Log — Incrio

**Current Phase:** Phase 1 Complete (13/14 Manual Checks Passed; Lifecycle & Persistence Hardened)  
**Next Gate:** Awaiting user approval for **Phase 2: Persistence & Domain Core**.

## Phase 1 Summary & Fixes

- **Multi-Widget PoC:** Implemented `WidgetStateRegistry`, per-`appWidgetId` DataStore persistence (`PocCounterStore`), bounded 8-entry `DotMatrixRenderer` bitmap cache, `IncrioPocWidget` (`SizeMode.Responsive`), `PocIncrementAction`, `IncrioPocWidgetReceiver`, and per-widget management in `MainActivity`.
- **Lifecycle & Persistence Hardening (Post-Testing Audit):**
  - Fixed `NullPointerException` in `IncrioPocWidgetReceiver.onDeleted` caused by calling `goAsync()` after `super.onDeleted()` (moved widget removal cleanup onto `IncrioApplication.applicationScope`).
  - Guarded synthetic pin-preview `appWidgetId = 0` so `requestPinGlanceAppWidget` previews do not persist phantom `w_0_*` entries.
  - Added `ReplaceFileCorruptionHandler` and `IOException` error handling around DataStore reads/writes.
  - Removed verbose Phase 1 timing logs (`Log.i("IncrioPoc", ...)`).

## Latency Comparison (`10AG25395N001RN`, Android 17)

| Metric | Before (Shared Store) | After (Per-Widget + In-Memory Emit) |
| :--- | :--- | :--- |
| **Tap 1 (`store.handleTap`)** | `24–65 ms` (`readMs=7–13`, `editMs=16–49`) | `1–8 ms` (`memMs=0–2`, `persistMs=0`) |
| **Tap 2 (Warm `SessionWorker`)** | `27–86 ms`, recomposed **all** widgets (`6` buckets for 2 widgets) | `44–79 ms` (`memMs=0–4`, `renderMs=2–3`), recomposed **only** tapped widget (`3` buckets) |
| **Tap 2 During Flash `fsync` Spike** | Blocked `compose` until `fsync` completed | `compose` ran immediately on `StateFlow` (`11:59:35.585`) while `persistMs=684 ms` finished asynchronously (`11:59:35.591`) |
| **Cold `SessionWorker` / Process Init** | `585 ms` (`storeMs=19`, `provideGlance+compose=496 ms`) | `store.hydrate=10–391 ms`, cold `DotMatrixRenderer` classload `943 ms` once (`0–4 ms` warm), `WorkManager` wakeup remains ~`250–300+ ms` |

## Verification Results

- **Manual Testing:** `13/14` functional checks passed with zero confirmed failures (only comparative refresh performance remained unverified during manual testing, now quantified via device logs above).
- **Unit Tests & Build (`./gradlew.bat testDebugUnitTest assembleDebug --no-daemon`):** Verified after final cleanup edits (`18/18` unit tests passed across `BaselineEnvironmentTest`, `DoubleTapDetectorTest`, `DotMatrixGlyphsTest`, `WidgetStateRegistryTest`).
- **Device Launch (`10AG25395N001RN`):** Updated APK installed and launched cleanly with zero `AndroidRuntime:E` errors.

## Outstanding Limitations

1. **Glance `SessionWorker` Cold Wakeup:** After ~45 s idle timeout, `WorkManager` / `JobScheduler` adds ~`250–300+ ms` before `provideGlance` starts; warm active sessions refresh in ~`44–79 ms`.
2. **Flash `fsync` Variance:** `DataStore.edit` persistence spikes up to `220–684 ms` under system I/O contention (decoupled from visual refresh via `StateFlow`).
3. **One-Time Cold Init:** First `DotMatrixRenderer` Paint/Canvas draw after cold process start observed up to `943 ms` once per process (`0–4 ms` thereafter).
4. **In-App Pinning:** Some OEM launchers ignore or suppress `requestPinGlanceAppWidget`; standard launcher widget picker remains the fallback.
