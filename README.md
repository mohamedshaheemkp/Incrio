# Incrio (`com.incrio.app`)

Minimal, offline-first Android home-screen widget app for tracking custom activities via double-tap counters.

> **Status:** Phase 0 complete (JDK 17, Android SDK 35, Gradle 8.10.2, debug build & unit tests verified). Awaiting approval for Phase 1 PoC.

## Stack

- **Language & Build:** Kotlin `2.0.21`, Gradle `8.10.2` (Kotlin DSL + Version Catalog), `minSdk = 26`
- **UI & Widgets:** Jetpack Compose, Jetpack Glance (`1.1.1`)
- **Storage & Architecture:** Room (`2.6.1`), DataStore (`1.1.1`), MVVM + Repository

## Documentation

| Document | Purpose |
| :--- | :--- |
| [Requirements](docs/REQUIREMENTS.md) | MVP functional & non-functional specs |
| [Architecture](docs/ARCHITECTURE.md) | MVVM structure, Room schema, widget constraints & PoC |
| [Design](docs/DESIGN.md) | Monochromatic palette, dot-matrix typography & widget layouts |
| [Roadmap](docs/ROADMAP.md) | Phased plan & measurable acceptance criteria |
| [Progress](docs/PROGRESS.md) | Build verification, technical notes & blockers |
| [Project Rules](.agents/rules/project.md) | Persistent engineering, safety & documentation rules |
