# Architecture — Incrio

Incrio (`com.incrio.app`) uses a single-module (`:app`) MVVM architecture backed by Room, DataStore, Jetpack Compose, and Jetpack Glance.

## 1. System Structure

```mermaid
flowchart TD
    UI["Compose UI (MainActivity & Config)"] --> VM["ViewModels (UDF State)"]
    Widget["Glance Widget (IncrioWidget & ActionCallback)"] --> UC["Domain Use Cases & DoubleTapDetector"]
    VM --> UC
    Widget --> Renderer["DotMatrixRenderer (Canvas -> Bitmap)"]
    UC --> Repo["TrackerRepository"]
    Repo --> Room["Room DB (Trackers, Events, WidgetBindings)"]
    UC --> DS["Preferences DataStore (App Prefs & Tap State)"]
```

### Key Architectural Decisions

| Decision | Choice | Trade-Off |
| :--- | :--- | :--- |
| **Module layout** | Single `:app` module (`ui/`, `widget/`, `domain/`, `data/`) | Faster builds and simpler wiring for MVP; clean package boundaries allow future extraction. |
| **Dependency injection** | Explicit `AppContainer` on `Application` | Avoids Hilt/KSP overhead in `ActionCallback` and `GlanceAppWidget` while staying interface-testable. |
| **State split** | Room for relational data; DataStore for lightweight prefs/tap state | Room `@Transaction` ensures atomic counter + history + Daily-mode updates; DataStore keeps tap checks fast. |

---

## 2. Data Model

```mermaid
erDiagram
    TRACKERS ||--o{ ACTIVITY_EVENTS : logs
    TRACKERS ||--o{ WIDGET_BINDINGS : bound_to

    TRACKERS {
        long id PK
        string name
        string mode "DAILY | FREQUENCY"
        int count "non-negative"
        string lastIncrementLocalDate "YYYY-MM-DD nullable"
        long createdAtEpochMs
        long updatedAtEpochMs
        int sortOrder
    }

    ACTIVITY_EVENTS {
        long id PK
        long trackerId FK
        string type "INCREMENT | UNDO | RESET | MANUAL_EDIT"
        int delta
        int valueAfter
        string localDate "YYYY-MM-DD"
        string zoneId
        long occurredAtEpochMs
        int sourceWidgetId "nullable"
    }

    WIDGET_BINDINGS {
        int appWidgetId PK
        long trackerId FK
        string themeId
        boolean showLabel
        long createdAtEpochMs
    }
```

### Widget Lifecycle Sync
- **`APPWIDGET_CONFIGURE`:** Initializes result as `RESULT_CANCELED`, binds `appWidgetId` in Room, explicitly calls `IncrioWidget().update(context, glanceId)`, and finishes with `RESULT_OK`.
- **`onDeleted()`:** Removes `WidgetBindingEntity` rows and tap timestamps for deleted `appWidgetId`s while preserving tracker history in Room.

---

## 3. Android Widget Constraints & Mitigations

Widgets render inside the **launcher process** via `RemoteViews`, imposing strict platform limits:

### 3.1 Double-Tap Detection (`ActionCallback`)
- **Constraint:** `RemoteViews` does not support `OnTouchListener`, `GestureDetector`, or native double-tap events—only discrete `PendingIntent` clicks.
- **Design:** `DoubleTapDetector` compares `SystemClock.elapsedRealtime()` against the previous tap timestamp per `appWidgetId` (in-memory `ConcurrentHashMap` backed by DataStore, with reboot-safe reset).
  - Tap within window (target `450 ms`): clears tap state, runs `IncrementUseCase`, updates widget.
  - Outside window: records timestamp and returns **without** calling `update()`.
- **Why no UI update on Tap 1:** Re-rendering `RemoteViews` on Tap 1 can cause launchers to replace the view hierarchy mid-gesture and drop Tap 2.
- **Cold-start risk:** If the OS killed the app process, Tap 1 incurs startup delay before `onAction()` runs. `IncrioApplication` must stay lightweight, and the `450–550 ms` window will be calibrated on physical hardware during the PoC.

```mermaid
sequenceDiagram
    participant User
    participant Launcher
    participant ActionCallback
    participant Room
    User->>Launcher: Tap 1
    Launcher->>ActionCallback: PendingIntent
    ActionCallback->>ActionCallback: Store timestamp (no widget update)
    User->>Launcher: Tap 2 (within ~450 ms)
    Launcher->>ActionCallback: PendingIntent
    ActionCallback->>Room: Atomic increment + history event
    ActionCallback->>Launcher: IncrioWidget.update()
```

### 3.2 Dot-Matrix Typography & IPC Bitmap Cap
- **Constraint:** `RemoteViews` `TextView` cannot reliably use `setTypeface()` or custom `res/font` files across launchers (`API 26–35+`).
- **Hybrid Rendering:** Render numerals via `DotMatrixRenderer` onto a tight-fit `Bitmap` (`ImageProvider`), and render optional labels with Glance `Text` (`FontFamily.Monospace`).
- **Memory Guard:** Android caps total `RemoteViews` bitmaps at `6 * screenWidth * screenHeight` bytes (`TransactionTooLargeException` / `IllegalArgumentException` if exceeded). Bitmaps are sized strictly to the active `SizeMode.Responsive` bucket and generated once per composition pass.

### 3.3 Resizing, Rounded Corners & Daily Rollover
- **Resizing:** Use `SizeMode.Responsive` buckets (`1x1`, `2x1`, `2x2`, `4x2`) rather than `SizeMode.Exact` to avoid unnecessary re-composition and bitmap churn.
- **Rounded Corners:** Align with `system_app_widget_background_radius` on `API 31+` and use rounded background fallbacks on `API 26–30`.
- **Daily Mode:** Compare `lastIncrementLocalDate` against `LocalDate.now(ZoneId.systemDefault())`. Refresh indicators on `ACTION_DATE_CHANGED` / `ACTION_TIMEZONE_CHANGED` without background polling.

---

## 4. Technical Proof of Concept (Phase 1 Scope)

Before building Room schemas or full UI, Phase 1 isolates and validates the two riskiest mechanics:

1. `IncrioPocWidget` + `GlanceAppWidgetReceiver` with `SizeMode.Responsive` (`1x1`, `2x1`, `2x2`).
2. `DotMatrixRenderer` rendering `0`–`999` onto bounded `Bitmap`s + optional label.
3. `PocIncrementAction` using `DoubleTapDetector` (`450 ms` default) and DataStore counter.
4. Minimal `MainActivity` button for `AppWidgetManager.requestPinAppWidget` (`API 26+`) and reset.

### PoC Pass Criteria
- **Warm double-taps:** >= 19/20 rapid double-taps increment by `1`.
- **Single taps (> 1s apart):** 0/20 increment.
- **Burst taps (3–4 rapid taps):** No accidental extra increments after a confirmed double-tap.
- **Cold-start double-taps (after force-stop, 10 trials):** Document success rate and finalize window (`450–550 ms`).
- **Resizing:** Clean rendering across `1x1`, `2x1`, `2x2` with zero `TransactionTooLargeException`.
