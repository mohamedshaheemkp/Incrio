---
trigger: always_on
description: Persistent engineering, architecture, safety, and documentation rules for Incrio (Android).
---

# Incrio — Project Rules

## 1. Product & Technology Baseline
- **Official Application Name**: Incrio (`com.incrio.app`).
- **Platform**: Native Android (`minSdk = 26`).
- **Core Stack**: Kotlin, Jetpack Compose, Jetpack Glance (`glance-appwidget`), Room, DataStore, MVVM, Gradle (Kotlin DSL + Version Catalogs), Git.
- **Offline-First Invariant**: Core features must work 100% offline with local persistent storage. Do not request `INTERNET` permission or add cloud/analytics SDKs in MVP.

## 2. Development & Approval Workflow
- Work on **one development phase at a time** as defined in `docs/ROADMAP.md`.
- Do not install external dependencies, SDKs, or Gradle libraries without explicit user approval.
- Do not start application code implementation until the current planning/documentation phase is approved.
- After completing each phase:
  1. Update `docs/PROGRESS.md` with completed work, verification results, blockers, and next steps.
  2. Summarize key technical decisions and trade-offs.
  3. Request explicit user approval before starting the next phase.

## 3. Android & Widget Engineering Standards
- Follow official Android and Jetpack documentation strictly. Never invent APIs or assume unsupported `RemoteViews` / Glance capabilities.
- Respect `RemoteViews` constraints:
  - No raw touch listeners (`OnTouchListener`) or `GestureDetector` in widgets; use `PendingIntent` / Glance `ActionCallback`.
  - Do not rely on `TextView.setTypeface()` in `RemoteViews` for custom fonts; render dot-matrix numerals as `Bitmap` (`ImageProvider`) bounded well under `6 * screenWidth * screenHeight` bytes and deduplicated across `SizeMode.Responsive` buckets.
  - Handle `appWidgetId` lifecycle cleanly (`APPWIDGET_CONFIGURE` result initialization, `onDeleted` / `onDisabled` cleanup).
- Keep Room as the single source of truth for trackers, counter values, widget bindings, and activity history.
- Write deterministic JVM unit tests for domain rules (Daily vs Frequency mode, calendar-day boundaries, undo/reset, double-tap timing).

## 4. Physical Device & ADB Safety Rules
When testing on the user's personal Android phone:
- Never root the device, unlock its bootloader, or perform a factory reset.
- Never modify system settings, partitions, or system applications.
- Never access, modify, or delete personal files, or uninstall unrelated applications.
- Restrict ADB operations strictly to `com.incrio.app`, device connectivity verification (`adb devices`), and Incrio-specific debugging/logging (`adb install`, `adb uninstall com.incrio.app`, filtered `adb logcat`).
- Request explicit user approval before executing any destructive or device-wide ADB/shell commands.

## 5. Design & Code Standards

### Visual Direction
- Maintain the minimal monochromatic, near-black, dot-matrix aesthetic specified in `docs/DESIGN.md` and `references/`.

### Code
- Write clean, simple, readable and maintainable code.
- Use meaningful names and consistent conventions.
- Prefer straightforward solutions over unnecessary abstractions.
- Add comments only when they explain non-obvious logic.
- Avoid redundant code, dependencies and boilerplate.
- Follow established Android and Kotlin best practices.

### Documentation
- Keep Markdown files short, clear and well-structured.
- Use natural, professional language.
- Avoid repetition, filler and generic AI-generated wording.
- Use Mermaid diagrams, visual references and tables where they improve understanding.
- Document important decisions, constraints and progress without excessive detail.

### Communication
- Be direct, concise and technically accurate.
- Summarize build results instead of dumping logs.
- Explain what changed, why it changed and any remaining issues.
- Prioritize clarity over complexity.
