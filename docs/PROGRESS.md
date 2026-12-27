# Progress Log — Incrio

- **Current State:** **Phases 0–5 Complete + Dot-Matrix Wave & App Motion Pass** (`0.2.1`, `main`, R8 release APK installed on device) — ready for GitHub Release upload.
- **On Device (`10AG25395N001RN`):** Signed release APK (`app-release.apk`, `com.incrio.app`, `versionCode = 3`, `0.2.1`) installed via `adb install -r` and cold-launched cleanly (`Status: ok`, zero `com.incrio.app` runtime errors).

## Latest Verification

- **Gradle:** `testDebugUnitTest`, `assembleDebug`, `lintDebug`, `compileIsolatedTestAndroidTestKotlin`, `assembleRelease` — **BUILD SUCCESSFUL** (`0` compiler errors, `0` lint errors, `lintVitalRelease` passed).
- **Unit Tests (`testDebugUnitTest`):** `53` passed, `0` failed, `0` skipped (`DotMatrixWaveTest` added, `WidgetLayoutPolicyTest` updated for `WidgetWaveState`).
- **Release APK (`app-release.apk`, R8 + resource shrinking + v2 signed):** `2,627,833` bytes (`~2.51 MB`).
- **Debug APK (`app-debug.apk`):** `13,352,681` bytes (`~12.73 MB`).
- **Offline Invariant:** Zero `android.permission.INTERNET` in merged release manifest, zero added Gradle dependencies, zero Room schema changes.

### 6. Phase 3 — Production Widgets & Configuration Flow
- Replaced superseded PoC widget files (`IncrioPocWidget`, `IncrioPocWidgetReceiver`, `PocIncrementAction`, `incrio_poc_widget_info.xml`) with production `com.incrio.app.widget.*`:
  - [IncrioWidget.kt](../app/src/main/java/com/incrio/app/widget/IncrioWidget.kt): `SizeMode.Responsive` with 4 buckets (`96×96`, `190×96`, `190×190`, `310×110`), read-only `provideGlance` (zero orphan DB rows on cancel), per-widget color presets, and Daily mode green completion indicator (`doneAccent`).
  - [IncrioWidgetReceiver.kt](../app/src/main/java/com/incrio/app/widget/IncrioWidgetReceiver.kt): cleans up only `widget_bindings` on `onDeleted()`, preserving tracker rows and history.
  - [WidgetIncrementAction.kt](../app/src/main/java/com/incrio/app/widget/WidgetIncrementAction.kt): updates tapped widget and any sibling widgets bound to the same tracker.
  - [WidgetConfigurationActivity.kt](../app/src/main/java/com/incrio/app/widget/WidgetConfigurationActivity.kt): `APPWIDGET_CONFIGURE` + `reconfigurable` activity defaulting immediately to `RESULT_CANCELED`; supports creating a new tracker or binding an existing one, picking a color preset, toggling label visibility, and live preview.
  - [WidgetThemePresets.kt](../app/src/main/java/com/incrio/app/widget/WidgetThemePresets.kt): 4 monochromatic presets (`Obsidian`, `Void`, `Paper`, `Slate`) with WCAG AA standard and WCAG AAA increased-contrast variants.
- Extended `WidgetBindingDao.updateThemeId(...)` and `TrackerRepository` (`allTrackers`, `getBoundWidgetOrNull`, `getWidgetIdsForTracker`, `configureWidget`, `setWidgetTheme`).
- Added reusable [WidgetThemePicker.kt](../app/src/main/java/com/incrio/app/ui/components/WidgetThemePicker.kt) (`WidgetThemeSwatchRow`) and wired preset switching into [WidgetSettingsScreen.kt](../app/src/main/java/com/incrio/app/ui/screens/WidgetSettingsScreen.kt) and [MainActivity.kt](../app/src/main/java/com/incrio/app/MainActivity.kt).
- Stopped `MainActivity.refreshPlacedWidgets()` from auto-inserting unconfigured widget rows (`syncPlacedWidgets` removed from resume path).
- **Fixed:** `SuspiciousIndentation` lint error in `TrackerDetailScreen.kt` (committed in `d76b544`).
- **Pending manual device verification:** Place 3+ independent widgets (mixed Daily & Frequency, distinct color presets, label on/off), verify cancel leaves zero orphan rows, verify reboot persistence, and verify deleting a widget preserves tracker history.
- **Note on PoC → production upgrade:** Removing `IncrioPocWidgetReceiver` avoids duplicate entries in the launcher widget picker; any previously placed PoC widgets on device must be re-added after installing this build.

### 7. Flat 2D Launcher Icon
- Simplified `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, and `ic_launcher_monochrome.xml` from glassy/beveled gradients to a crisp flat 2D mark: matte obsidian `#0E0E10` background, muted slate `#7E8088` leading bars, and crisp `#F5F5F7` `i` bar + dot centered at `0.68` scale (no inner squircle rims, strokes, shadows, or glows).
- Updated [DESIGN.md](DESIGN.md).

### 8. Phase 4 & Phase 5 — Full FR-1–FR-11 App Flows & Hardening
- Added pure [TrackerValidation.kt](../app/src/main/java/com/incrio/app/domain/TrackerValidation.kt) (`MAX_NAME_LENGTH = 16`, `MAX_COUNT = 999_999_999`, `validateName`, `parseManualCount`) shared across Create, Edit, and Widget Configuration.
- Extended [TrackerRepository.kt](../app/src/main/java/com/incrio/app/data/TrackerRepository.kt) with `createTracker(...)` and `deleteTracker(...)` (cascades bindings & history and clears cached widget flows/tap timestamps).
- Updated [HomeLayoutPolicy.kt](../app/src/main/java/com/incrio/app/ui/screens/HomeLayoutPolicy.kt) (`IncrioDestination.TrackerDetail(trackerId, appWidgetId)`), [TrackersHomeScreen.kt](../app/src/main/java/com/incrio/app/ui/screens/TrackersHomeScreen.kt) (`UNPINNED` section + `CreateTrackerDialog` + merged TalkBack `contentDescription` on summary cards), [TrackerDetailScreen.kt](../app/src/main/java/com/incrio/app/ui/screens/TrackerDetailScreen.kt) (manual count field in `EditTrackerDialog`, `Delete tracker` menu item + confirmation dialog, `Pin to home screen` row when unpinned), [WidgetConfigurationActivity.kt](../app/src/main/java/com/incrio/app/widget/WidgetConfigurationActivity.kt) (aligned 16-char name limit), and [MainActivity.kt](../app/src/main/java/com/incrio/app/MainActivity.kt).
- Added [TrackerValidationTest.kt](../app/src/test/java/com/incrio/app/domain/TrackerValidationTest.kt), expanded [HomeLayoutPolicyTest.kt](../app/src/test/java/com/incrio/app/ui/screens/HomeLayoutPolicyTest.kt), and added `phase3And4_configureThemeCreateManualEditAndDeleteTracker()` to [IncrioRoomIntegrationTest.kt](../app/src/androidTest/java/com/incrio/app/data/IncrioRoomIntegrationTest.kt).

### 9. Repository & Dead-Code Cleanup
- Retired `com.incrio.app.poc` package completely: moved `DotMatrixGlyphs`, `DotMatrixRenderer`, `DoubleTapDetector`, and `WidgetLayoutPolicy` (+ matching unit tests) into `com.incrio.app.widget` and updated all imports.
- Removed dead methods `TrackerRepository.syncPlacedWidgets(...)` and `AppPreferencesStore.setDoubleTapWindowMs(...)`.
- Removed obsolete `BaselineEnvironmentTest.kt` (`2 + 2 == 4` Phase 0 placeholder).
- Cleaned stale comments in `WidgetLayoutPolicy.kt` and `app/proguard-rules.pro`.
- Audited all 16 drawables, XML resources, and UI components — zero unused assets remaining. Kept `design/logo-redesign/` (active Figma Bridge plugin) and `references/` (visual baselines).

### 10. Dot-Matrix Wave & App-Wide Motion Pass
- Added pure-Kotlin [DotMatrixWave.kt](../app/src/main/java/com/incrio/app/widget/DotMatrixWave.kt) (`DURATION_MS = 360`, `WIDGET_STEPS = 6`, permanent faint unlit socket bed, diagonal top-left → bottom-right phosphor crest, changed-digits-only masking, `mixArgb`) shared across widget bitmaps and Compose Canvas.
- Added [widget_counter_slot.xml](../app/src/main/res/layout/widget_counter_slot.xml) and upgraded [DotMatrixRenderer.kt](../app/src/main/java/com/incrio/app/widget/DotMatrixRenderer.kt), [IncrioWidget.kt](../app/src/main/java/com/incrio/app/widget/IncrioWidget.kt) (`WidgetWaveState`), [WidgetIncrementAction.kt](../app/src/main/java/com/incrio/app/widget/WidgetIncrementAction.kt) (`AppWidgetManager.partiallyUpdateAppWidget()` fast path), and [TrackerRepository.kt](../app/src/main/java/com/incrio/app/data/TrackerRepository.kt) (`TapActionResult.previousCount`).
- Upgraded [IncrioDotMatrixCounter.kt](../app/src/main/java/com/incrio/app/ui/components/IncrioDotMatrixCounter.kt) to render the same wave at 60/120 fps inside the app with `isDoneAccent` green completion sweep on [TrackerDetailScreen.kt](../app/src/main/java/com/incrio/app/ui/screens/TrackerDetailScreen.kt).
- Completed app-wide micro-interaction polish: parallel `IncrioDialog` alpha/scale entrance, vertical-slide `IncrioSnackbar`, `IncrioNavRow` pressed highlight + `3 dp` chevron nudge + tick, `IncrioSwitchRow` tick, `WidgetThemeSwatchRow` spring scale + check swap, morphing `WidgetSettingsScreen` / `WidgetConfigurationActivity` previews, Home `Sync` `360°` spin, `CONFIRM` haptic on `Add count`, Daily halo color blend, and subtle nav depth scale (`0.97f`).
- Added interactive motion preview & Figma storyboard script under [design/widget-motion/](../design/widget-motion/preview.html) and [DotMatrixWaveTest.kt](../app/src/test/java/com/incrio/app/widget/DotMatrixWaveTest.kt) (6 tests).

### Final Fresh-Install Smoke Checklist (Pending Device)
- [ ] Uninstall any debug-signed build once, then install `app-release.apk` (`~2.51 MB`).
- [ ] Verify flat 2D launcher icon (and Android 13+ themed icon if enabled).
- [ ] Create standalone tracker, increment, manual edit count, undo, reset, and delete tracker.
- [ ] Place 3+ independent widgets (Daily & Frequency, distinct color presets, label on/off); confirm canceling config leaves zero orphan rows.
- [ ] Remove one widget and verify its tracker appears under `UNPINNED` with history preserved.
- [ ] Reboot device and verify all widgets, counts, presets, and modes persist.
- [ ] Run `.\gradlew.bat connectedIsolatedTestAndroidTest` when phone is attached via USB.

## Prior Milestones

## What Changed

### 1. Repository & Build Cleanup
- Moved runtime font (`inter_variable.ttf`), 10 used icon drawables, and license files directly into `app/src/main/res/`.
- Added `app/src/main/res/drawable/ic_chevron_right.xml`.
- Removed the `foundationResources` Gradle sync hack from `app/build.gradle.kts`.
- Removed unused/duplicate root clutter: `design/`, `Branding/`, `prompt-gpt.md`, `Structure.txt`, `Screenshot 2026-12-15 004911.png`, `project_plan.md`, `workflow.md`, `docs/PHASE-10.1.md`, and 4 unused icons (`ic_history`, `ic_visibility`, `ic_visibility_off`, `ic_widgets_selected`).

### 2. Minimalist Neutral Palette & Fluid Motion
- Replaced the emerald-tinted `Tokens.kt` and redundant aliases with true neutral Light (`#F5F5F7` / `#FFFFFF`), OLED Dark (`#000000` / `#111113`), and WCAG AAA Increased Contrast palettes (green restrained to the Daily `Done` badge only).
- Upgraded `IncrioMotion.kt` with emphasized deceleration curves, spring press scales (`0.97f` / `0.92f`), sliding segmented pill physics, and counter tick/pop animations — all collapsing to `0 ms` under reduced motion.
- Updated `values/colors.xml`, `values-night/colors.xml`, and `IncrioPocWidget.kt` to match.

### 3. Screen & Component Refactor
- Replaced duplicate/cluttered card controls with calm, tappable `TrackerSummaryCard` rows in `TrackersHomeScreen.kt` (removed `"450 ms window"` and `"Widget #id"` clutter).
- Added **`TrackerDetailScreen.kt`** with hero dot-matrix counter, working **`+1`** (`TrackerRepository.incrementTracker`) & **`Undo`** capsules, sliding `Daily / Frequency` toggle, grouped navigation rows, edit dialog, reset confirmation, and live reverse-chronological Room `RECENT` history log.
- Refactored `WidgetSettingsScreen.kt`, `AppearanceSettingsScreen.kt`, and `PinHelpScreen.kt` onto inset grouped cards and animated `IncrioSegmentedControl`.
- Added smooth forward/back `AnimatedContent` slide + fade navigation in `MainActivity.kt` and updated `LocalLifecycleOwner` to `androidx.lifecycle.compose.LocalLifecycleOwner`.
- Deduplicated `TrackerRepository.getOrInitWidget` onto `getOrInitWidgetInTx`.

### 4. Brand Identity — Carved Bars (`0.2.1`)
- Updated [incrio_symbol.xml](../app/src/main/res/drawable/incrio_symbol.xml) to three bold rounded ascending bars + circular dot above the tallest bar, paired with live `Inter Medium` **`Incrio.`** lockup.
- Updated adaptive launcher icon (`ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`) with matte charcoal bevels and directional bottom-right ice-mint backlit rim glow.
- Removed obsolete `incrio_lockup.xml` and `incrio_wordmark.xml`.
- Verified: `.\gradlew.bat testDebugUnitTest assembleDebug` — **BUILD SUCCESSFUL** (`37s`, `40` unit tests passed, `0` warnings/errors).

### 5. Brand Identity — Liquid Bars + Dot (iOS Liquid Glass Redesign)
- Replaced **Carved Bars** drawables with **Liquid Bars + Dot** (`2:3:4` full-stadium ascending capsules + matching circular dot):
  - `incrio_symbol.xml`: clean single-color flat silhouette for the in-app `Incrio.` lockup.
  - `ic_launcher_background.xml`: deep obsidian matte diagonal base with soft radial ambient sheen.
  - `ic_launcher_foreground.xml`: concentric iOS-style squircle Liquid Glass rims (`58×58dp` outer bezel, `54×54dp` inner frosted card inside the `66dp` safe zone), two recessed frosted dark-glass bars, and a luminous frosted silver-white/ice-mint `i` bar + hovering dot.
  - `ic_launcher_monochrome.xml`: clean Android 13+ themed icon silhouette centered at `0.66` scale.
- Updated [DESIGN.md](DESIGN.md).
- Verified: `testDebugUnitTest` and `assembleDebug` passed with `0` drawable errors/warnings; `lintDebug` reported `1` pre-existing `SuspiciousIndentation` error in `TrackerDetailScreen.kt:210`.

## Archived Phase 2 / 10.8 Baselines
- Prior release APK (`app-release.apk`, R8 + v2 signed): `2,565,108` bytes (`~2.45 MB`), cold launch `474 ms`, foreground PSS `101,965 KB`, cached background PSS `55,850 KB`, idle CPU `0.0%`, `0` background jobs/alarms.
- Re-measure R8 release APK & on-device behavior after this UI refactor when ready.
