---
trigger: always_on
description: Persistent engineering, architecture, and workflow rules for Incrio (Android).
---

# Incrio — Project Rules

## 1. Product & Technology Baseline
- **Official Application Name**: Incrio (`com.incrio.app`).
- **Platform**: Native Android (`minSdk = 26`).
- **Core Stack**: Kotlin, Jetpack Compose, Jetpack Glance (`glance-appwidget`), Room, DataStore, MVVM, Gradle (Kotlin DSL + Version Catalogs), Git.
- **Offline-First Invariant**: All core features must work 100% offline with persistent local storage. Do not request `INTERNET` permission or add cloud/analytics SDKs during MVP.

## 2. Development & Approval Workflow
- Work on **one development phase at a time** as defined in `docs/ROADMAP.md`.
- **Do not** install external dependencies, SDKs, or Gradle libraries without explicit user approval.
- **Do not** begin application code implementation until the current planning/documentation phase is approved.
- After completing any phase:
  1. Update `docs/PROGRESS.md` with completed items, verification results, blockers, and next steps.
  2. Summarize significant technical decisions and trade-offs.
  3. Request explicit user approval before starting the next phase.

## 3. Android & Widget Engineering Standards
- Follow official Android and Jetpack documentation strictly. **Never invent APIs** or assume unsupported `RemoteViews` / Glance capabilities.
- Respect `RemoteViews` architectural constraints:
  - No raw touch listeners (`OnTouchListener`) or native `GestureDetector` inside widgets; interactions must use `PendingIntent` / Glance `ActionCallback`.
  - Do not rely on `TextView.setTypeface()` in `RemoteViews` for custom fonts; use programmatic `Bitmap` rendering (`ImageProvider`) for dot-matrix typography, keeping total `RemoteViews` bitmap memory strictly within platform bounds (`< 6 * screenWidth * screenHeight` bytes) and deduplicated across `SizeMode.Responsive` buckets.
  - Handle `appWidgetId` lifecycle cleanly (`APPWIDGET_CONFIGURE` result initialization, `onDeleted` / `onDisabled` cleanup).
- Keep Room as the single source of truth for trackers, counter values, widget bindings, and activity history events.
- Write deterministic unit tests for domain rules (Daily vs Frequency mode, calendar-day boundaries, undo/reset, double-tap timing logic) without requiring an Android device.

## 4. Design & Code Quality
- Maintain the minimal monochromatic, near-black, dot-matrix aesthetic specified in `docs/DESIGN.md` and `references/`.
- Avoid unnecessary dependencies, premature modularization, and overengineering.
- Preserve existing comments and documentation unless intentionally updating behavior.
