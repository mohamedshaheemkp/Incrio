# Architecture — Incrio

Incrio (`com.incrio.app`) uses a lightweight, event-driven single-module (`:app`) architecture with Room, DataStore, Jetpack Compose, and Jetpack Glance.

## 1. System Structure

```mermaid
flowchart TD
    UI["Compose UI (MainActivity & Config)"] --> Repo["TrackerRepository"]
    Widget["Glance Widget (IncrioWidget & ActionCallback)"] --> Detector["DoubleTapDetector (in-memory tap window)"]
    Detector --> Repo
    Widget --> Renderer["DotMatrixRenderer (Canvas -> bounded Bitmap)"]
    Repo --> Rules["Pure Domain Rules (DailyModePolicy)"]
    Repo --> Room["Room SQLite WAL (Trackers, Events, WidgetBindings)"]
    Repo --> Prefs["Preferences DataStore (App Preferences Only)"]
```

### Key Architectural Decisions

| Decision | Choice | Trade-Off |
| :--- | :--- | :--- |
| **Module & layer layout** | Single `:app` module, concrete `TrackerRepository` + pure rule helpers | Eliminates `*UseCase`, repository interface, and DI framework boilerplate while keeping domain rules 100% JVM-testable. |
| **Persistence split** | **Room** for trackers, activity history, and widget bindings; **DataStore** for app preferences only | Room provides $O(1)$ append-only history, indexed queries, and atomic `@Transaction` updates without duplicating widget state in DataStore. |
| **Event-driven idle model** | Zero polling, alarms, or periodic `WorkManager` jobs | Daily mode checks `LocalDate.now()` at tap time; widgets stay completely idle (`0` CPU/battery) between user interactions. |
| **Non-blocking widget refresh** | Per-`appWidgetId` in-memory `StateFlow` emitted before Room/disk commit completes | Keeps active Glance recomposition fast (~`44–79 ms` warm) while still awaiting durable storage before `ActionCallback` returns. |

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

### Safe Phase 1 → Phase 2 Migration
- On initial Room hydration, if legacy `incrio_poc` DataStore keys (`w_<appWidgetId>_count/label/show_label`) exist, `Phase1DataMigrator` creates corresponding `TrackerEntity` + `WidgetBindingEntity` rows inside one Room `@Transaction` (plus an initial `MANUAL_EDIT` seed event when `count > 0`) and clears the legacy keys so no duplicate persistent state remains.

### Widget Lifecycle Sync
- **Creation / Configure:** New `appWidgetId`s bind to a `TrackerEntity` (initializing `count = 0`) and ignore synthetic pin-preview IDs (`appWidgetId <= 0`).
- **Deletion (`onDeleted`):** Deletes only the `WidgetBindingEntity` row and in-memory tap timestamp via `IncrioApplication.applicationScope` (never calling `goAsync()` after `super.onDeleted()`), preserving tracker data and history.

---

## 3. Android Widget Constraints & Mitigations

- **Double-Tap Detection:** `RemoteViews` lacks `OnTouchListener` and `GestureDetector`. `DoubleTapDetector` evaluates `SystemClock.elapsedRealtime()` in memory (`450 ms` default window) with zero disk writes on Tap 1 and no Tap 1 widget re-render.
- **Dot-Matrix Typography:** `RemoteViews` `TextView` cannot load arbitrary `res/font` files reliably. `DotMatrixRenderer` draws 5×7 circular dots to a tight-fit `ARGB_8888` `Bitmap` shared across `SizeMode.Responsive` buckets (`<= 4` cached bitmaps) well under Android 17's `6 * width * height` byte cap (`IllegalArgumentException`).
- **Resizing & Corners:** `SizeMode.Responsive` (`96×96 dp`, `190×96 dp`, `190×190 dp`, `4×2` in Phase 3) avoids `SizeMode.Exact` overhead; `cornerRadius(24.dp)` maintains rounded geometry on API 26+.
- **Glance Session Wakeup:** Idle sessions (~45 s timeout) incur ~`250–300+ ms` `WorkManager` / `JobScheduler` wakeup overhead inherent to Jetpack Glance.
