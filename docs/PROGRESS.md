# Progress Log — Incrio

**Current Phase:** Phase 2 Verification In Progress on Branch `phase-2`  
**Next Gate:** Approve `androidTestImplementation` test-runner dependencies (`androidx.test.ext:junit`, `androidx.test:runner`) to run Room integration tests and on-device Room tap-latency benchmark before merging Phase 2.

## Verification Results (Phase 2)

- **Process Termination & Relaunch Persistence (`10AG25395N001RN`):**
  - Inspected `databases/incrio.db` via `run-as com.incrio.app sqlite3`:
    - Before `am force-stop`: `trackers` (`1|FOCUS|FREQUENCY|4|2026-12-15`, `2|gym|DAILY|1|2026-12-15`), `widget_bindings` (`44|1|0`, `48|2|1`), and `activity_events` (`INCREMENT`, `UNDO`, `RESET` rows).
    - After `am force-stop com.incrio.app` (`PID` terminated) and cold relaunch (`TotalTime: 557 ms`): exact same `trackers` and `widget_bindings` rows persisted intact.
- **Idle CPU, Background Memory & Battery/Job Audit (`com.incrio.app`):**
  - **Steady-State Idle CPU (`top -n 2 -d 1`):** `0.0%` CPU (`1` sleeping thread, `0` running, `TIME+` unchanged at `0:03.84`).
  - **Background Memory (`dumpsys meminfo` after Home intent):** `TOTAL PSS: 93,654 KB` (`Graphics: 8,880 KB`, `Java Heap: 9,892 KB`, `Native Heap: 22,292 KB`, `Code: 21,924 KB`, `Bitmap (malloced): 415 KB`, `SQL: 615 KB`).
  - **Battery & Jobs (`dumpsys jobscheduler`, `dumpsys batterystats`):** `0` running/staged jobs (`#runEJ=0 #runReg=2 #stagedEJ=0 #stagedReg=0`, `SystemJobService` uptime `0 ms`), `0` wakeup attributions, `0` Wi-Fi/radio/sensor usage.

## Phase 1 vs. Phase 2 Comparison (`10AG25395N001RN`, Android 17)

| Metric | Phase 1 (DataStore + `glance-material3`) | Phase 2 (Minimal Room + App-Prefs DataStore) | Delta |
| :--- | :--- | :--- | :--- |
| **Debug APK Size** | `12,524,174` bytes | `12,069,068` bytes | `-455,106` bytes (`-444 KB`) |
| **Cold Launch (`MainActivity`)** | `1177 ms` | `1067 ms` (post-install) / `531–559 ms` (warm OS cache) | Faster |
| **Foreground `dumpsys meminfo`** | `171,365 KB` PSS (`SQL: 362 KB`) | `146,132–153,391 KB` PSS (`SQL: 629–684 KB`) | `+267–322 KB` SQLite WAL for `incrio.db` |
| **Background `dumpsys meminfo`** | Not measured in Phase 1 | `93,654 KB` PSS (`Graphics: 8,880 KB`) | `0.0%` idle CPU |
| **Warm Tap 2 Refresh Latency** | `44–79 ms` | Not yet directly measured post-Room | Pending Room integration/latency test |

## Remaining Gaps / Blockers

1. **Room Integration Tests (`androidTest`):** `debugAndroidTestCompileClasspath` has no `androidx.test` / `junit` artifacts yet. Adding test-only `androidx.test.ext:junit` + `androidx.test:runner` (`androidTestImplementation`, zero impact on production APK) requires user approval per project rules.
2. **Post-Migration Tap Latency Measurement:** Room WAL tap-to-refresh latency on `10AG25395N001RN` has not been timed directly in milliseconds yet (will be measured once `androidTest` or timing verification is approved).
