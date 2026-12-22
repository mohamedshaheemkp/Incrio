# Incrio (`com.incrio.app`)

Minimal, offline-first Android home-screen widget app for tracking custom activities via double-tap dot-matrix counters.

## Stack

- **Language & Build:** Kotlin `2.0.21`, Gradle `8.10.2` (Kotlin DSL + Version Catalog), `minSdk = 26`, `compileSdk = 35`
- **UI & Widgets:** Jetpack Compose (Material 3 + custom fluid motion), Jetpack Glance (`1.1.1`)
- **Storage:** Room (`2.6.1`), DataStore Preferences (`1.1.1`)
- **Offline-First:** Zero `INTERNET` permission, zero analytics, zero external SDKs.

## Build & Verify

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
```

## Documentation

| Document | Purpose |
| :--- | :--- |
| [Requirements](docs/REQUIREMENTS.md) | MVP functional & non-functional specs |
| [Architecture](docs/ARCHITECTURE.md) | Module layout, Room schema, widget constraints |
| [Design](docs/DESIGN.md) | Neutral minimalist palette, motion tokens & widget specs |
| [Roadmap](docs/ROADMAP.md) | Phased delivery plan |
| [Progress](docs/PROGRESS.md) | Build verification, metrics & current status |
| [Project Rules](.agents/rules/project.md) | Engineering, safety & style rules |
