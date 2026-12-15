# Progress Log — Incrio

**Current Phase:** Phase 2 Complete on Branch `phase-2` (All Automated Unit & Room Integration Tests Passed; R8 Release Verified)  
**Next Gate:** Awaiting user approval to merge `phase-2` and begin **Phase 3: Widget Feature Complete**.

## Summary of Phase 2 Verification

- **Unit Tests (`testDebugUnitTest`):** `18` passed, `0` failed, `0` skipped (`BaselineEnvironmentTest` 1, `Phase1MigrationParserTest` 1, `TrackerRulesTest` 6, `DotMatrixGlyphsTest` 4, `DoubleTapDetectorTest` 6).
- **Room Integration Tests (`connectedDebugAndroidTest` on `10AG25395N001RN`):** `3` passed, `0` failed, `0` skipped (`IncrioRoomIntegrationTest`: `phase1Migration_transfersLegacyDataAndDeletesLegacyFile`, `atomicTransaction_rollsBackOnFailure`, `repositoryPersistenceAndWidgetIsolation_surviveDatabaseReopen`).
- **Local Release Signing & R8 Verification:**
  - Keystore generated outside repo (`%USERPROFILE%\.android\incrio-release-test.jks`), configured via gitignored `local.properties` (zero credentials committed).
  - `assembleRelease` produced signed `app-release.apk` (`1,936,909` bytes, ~`1.85 MB`).
  - R8 `mapping.txt` verified `IncrioApplication`, `MainActivity`, `IncrioDatabase`, `IncrioDatabase_Impl`, `IncrioPocWidgetReceiver`, and `PocIncrementAction` preserved intact.
  - Side-by-side `releaseTest` (`com.incrio.app.reltest`) installed, cold-launched (`702 ms`), measured foreground/background PSS, and uninstalled cleanly with zero `AndroidRuntime:E` errors.

## Final Measurements (`10AG25395N001RN`, Android 17)

| Metric | Debug Build (Phase 2) | Release Build (R8 + Locally Signed) |
| :--- | :--- | :--- |
| **APK Size** | `12,052,729` bytes (`11.49 MB`) | `1,936,909` bytes (`1.85 MB`) |
| **Cold Launch (`MainActivity`)** | `531–559 ms` (warm OS cache) / `1067–1117 ms` | `702 ms` |
| **Foreground PSS (`TOP`, Screen On)** | `146,132–153,391 KB` (`Java: 12.8–16.7 MB`, `Code: 22.9–31.6 MB`) | `120,699 KB` (`Java: 4.6 MB`, `Code: 7.3 MB`) |
| **Cached Background PSS** | `82,720–86,888 KB` (1–15m idle, `curProcState=16`) | `52,688 KB` (10s after Home, `curProcState=15`) |
| **Idle CPU (`top`)** | `0.0%` | `0.0%` |
| **SQL Memory (`incrio.db` + `workdb`)** | `606–684 KB` | `499 KB` |

## Limitations & Notes

- **UTP `connectedDebugAndroidTest` Teardown:** AGP's instrumentation test runner uninstalled `com.incrio.app` at teardown (resetting on-device `incrio.db` from earlier manual tests); `app-debug.apk` was reinstalled afterward (`TotalTime: 1117 ms`).
- **Release Widget Tap Timing:** R8 preservation of `PocIncrementAction`, `IncrioPocWidgetReceiver`, and `IncrioDatabase_Impl` was verified in `mapping.txt` and `MainActivity` launch (`GlanceAppWidgetManager`), though live home-screen widget double-taps on the temporary `reltest` package and post-Room millisecond tap latency were not separately logged on the launcher.
