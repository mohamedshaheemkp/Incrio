# Incrio (`com.incrio.app`)

A minimal, offline-first Android home-screen widget application for tracking custom activities by double-tapping a widget to increment its counter.

> **Status:** Phase 0 complete (JDK 17, Android SDK 35, Gradle 8.10.2, debug build & unit tests verified). Awaiting approval to start Phase 1 PoC.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (companion app), Jetpack Glance (home-screen widgets)
- **Persistence:** Room (trackers, widget bindings, activity history), DataStore (preferences & tap state)
- **Architecture:** MVVM + Repository + Domain Use Cases
- **Build & VCS:** Gradle (Kotlin DSL), Git
- **Minimum SDK:** API 26 (Android 8.0)

## Documentation

- [Requirements](docs/REQUIREMENTS.md) — MVP functional & non-functional requirements
- [Architecture](docs/ARCHITECTURE.md) — MVVM layers, Room schema, Android widget constraints & Technical PoC
- [Design](docs/DESIGN.md) — Monochromatic aesthetic, dot-matrix typography & responsive widget specs
- [Roadmap](docs/ROADMAP.md) — Phased implementation plan & measurable acceptance criteria
- [Progress](docs/PROGRESS.md) — Current status, blockers & next steps
- [Project Rules](.agents/rules/project.md) — Persistent engineering & workflow rules
