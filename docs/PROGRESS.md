# Progress Log — Incrio

**Current Phase:** Phase 2 Implemented on Branch `phase-2` (Automated Build, Tests & Migration Verified; Pending Manual Tap/Mode Check)  
**Next Gate:** Complete manual device verification of Room-backed Daily/Frequency, Undo/Reset, and tap responsiveness, then request approval for **Phase 3: Widget Feature Complete**.

## Implemented (Phase 2)

| Area | Summary |
| :--- | :--- |
| **Docs & Pruning** | Updated `docs/ARCHITECTURE.md` and `docs/ROADMAP.md` for Option A; removed unused `androidx.glance:glance-material3`; reduced `DotMatrixRenderer` cache from `8` to `4` entries. |
| **Domain Rules** | Added pure-Kotlin `CountingMode`, `EventType`, `DailyModePolicy`, and `TrackerRules` (Daily 1/day gate, Frequency unlimited, safe Undo >= 0 with Daily rollback, Reset, Manual Edit). |
| **Room & Migration** | Added `IncrioDatabase` (`exportSchema = true`, `schemas/.../1.json`), `TrackerEntity`, `ActivityEventEntity`, `WidgetBindingEntity`, DAOs, `AppPreferencesStore` (app prefs only), and `Phase1DataMigrator`. |
| **Repository & Sync** | Implemented concrete `TrackerRepository` (no `*UseCase`/DI overhead) wiring `IncrioPocWidget`, `PocIncrementAction`, `IncrioPocWidgetReceiver`, and `MainActivity` to Room with immediate per-widget `StateFlow` updates. |

## Before vs. After Measurements (`10AG25395N001RN`, Android 17)

| Metric | Phase 1 Baseline (Before) | Phase 2 Option A (After) | Delta / Notes |
| :--- | :--- | :--- | :--- |
| **Debug APK Size** | `12,524,174` bytes (`11.94 MB`) | `12,069,068` bytes (`11.51 MB`) | **`-455,106` bytes (`-444 KB`)** (`-520,713` bytes from removing `glance-material3`, `+65,607` bytes from Room layer) |
| **Cold Launch (`MainActivity`)** | `1177 ms` (`PID=17023`) | `1067 ms` (`PID=17624`) | `-110 ms` |
| **Foreground `dumpsys meminfo`** | `TOTAL PSS: 171,365 KB` (`Java: 4,692`, `Native: 5,428`, `Graphics: 87,886`, `SwapPss: 45,486`, `SQL: 362 KB`) | `TOTAL PSS: 153,391 KB` (`Java: 16,716`, `Native: 22,492`, `Graphics: 54,255`, `SwapPss: 150`, `SQL: 684 KB`) | `incrio.db` WAL adds `322 KB` SQL memory (`workdb` `362 KB` -> total `684 KB`); `Bitmap (malloced)` steady (`415 KB` -> `416 KB`) |
| **Storage Cleanup** | `incrio_poc.preferences_pb` | `incrio.db` (`4 KB` + `86.5 KB` WAL + `32 KB` SHM); `incrio_poc.preferences_pb` deleted | Zero duplicate persistent state verified via `run-as com.incrio.app` |
| **Interaction Latency** | Warm Tap 2: `44–79 ms` | Pending manual post-migration tap check | Non-blocking `StateFlow` emission preserved ahead of Room transaction |

## Verification Results

- **Gradle (`./gradlew.bat testDebugUnitTest assembleDebug --no-daemon`):** `BUILD SUCCESSFUL` (`44 actionable tasks: 14 executed, 30 up-to-date`).
- **JVM Unit Tests:** `18` passed, `0` failed, `0` skipped:
  - `BaselineEnvironmentTest` (`1/1`), `Phase1MigrationParserTest` (`1/1`), `TrackerRulesTest` (`6/6`), `DotMatrixGlyphsTest` (`4/4`), `DoubleTapDetectorTest` (`6/6`).
- **Room Schema:** Exported at `app/schemas/com.incrio.app.data.local.IncrioDatabase/1.json`.
- **Physical Device (`10AG25395N001RN`):** Installed, migrated legacy `incrio_poc` DataStore cleanly, launched `MainActivity` with zero `AndroidRuntime:E` / `IncrioMigration:W` / `IncrioPrefs:E` errors.

## Pending Manual Verification

1. Verify migrated widget counts/labels match pre-update values on the home screen.
2. Double-tap widgets in **Freq** and **Daily** modes (`Mode: Daily` caps at +1 per day; `Undo` allows re-incrementing today).
3. Test `Save` label, `Hide/Show Label`, `Undo`, and `Reset` per widget in `MainActivity` and verify only the targeted widget refreshes.
4. Confirm warm double-tap responsiveness with Room WAL matches Phase 1 (`~44–79 ms` perceived instant update).
