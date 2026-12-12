# ApplyMate for Android

Native Android job & internship application tracker built with **Kotlin**, **Jetpack Compose**, and **Clean Architecture** — designed with visual and feature parity alongside [ApplyMate for iOS](https://github.com/XenchinRyu7/ApplyMate).

## Features
- **Calm, Focused Pipeline UI**: Track applications across `Saved → Applied → Assessment → Interview → Offer` with live search, status filter pills, 4-column hairline KPI strip, *Up Next* schedule highlight, interactive 5-step stage stepper, and activity timelines.
- **Anti-Ghosting Radar**: Automatically surfaces silent applications past your configurable follow-up window (default 7 days) or likely ghosted threshold (14 days), complete with an unread badge on the Follow-Up tab.
- **Multi-App Connectors**:
  - Smart URL parser & live OpenGraph metadata fetcher for **LinkedIn, Glints, JobStreet, Kalibrr, Dealls, Indeed, Wellfound, Greenhouse, Lever, and Workday** + **Clipboard Smart Banner** on resume.
  - Bilingual (**Bahasa Indonesia & English**) Follow-Up Composer launching directly into **WhatsApp (`wa.me`)** or **Email (`mailto:`)** with automatic timeline logging.
  - Native **Android Calendar** insert intent & **`.ics` RFC 5545** share export + **CSV Import/Export** (Notion / Google Sheets / Excel compatible).
- **Insights & Settings**: Animated Pipeline Funnel breakdown, per-portal response rate metrics, customizable Anti-Ghosting day steppers, Light & Dark mode support.

## Design System Parity (iOS ↔ Android)
Both apps share the exact same calm Apple-HIG-inspired token system over native components:
- **Canvas**: `#F2F2F7` (Light) / `#000000` (Dark)
- **Grouped Surface**: `#FFFFFF` (Light) / `#1C1C1E` (Dark) with `0.5dp` hairline borders
- **Accent Indigo**: `#3D54C7` (Light) / `#7385F0` (Dark)
- **Semantic Status**: Emerald `#219E63` (Offer/Response), Info Blue `#2E7AE0` (Interview), Amber `#D9851F` (Follow-Up Due), Rose `#D14045` (Likely Ghosted / Rejected)
- **Typography**: Tabular numerals (`tnum`) on KPI counters, day badges, and funnel counts

## Architecture (Clean Architecture)
```text
app/src/main/java/dev/saefulrdevs/applymate/
├── app/                        # Composition Root (AppContainer, MainActivity)
├── domain/
│   ├── entities/               # Pure Kotlin models (JobApplication, Stage, Platform, Risk)
│   ├── repositories/           # ApplicationRepository interface
│   └── usecases/               # JobURLParser, AntiGhostingEvaluator, FollowUpComposer
├── data/
│   ├── repositories/           # JsonApplicationRepository (atomic persistence)
│   └── connectors/             # JobMetadataFetcher (OpenGraph), DataPortability (.ics & CSV)
└── presentation/
    ├── theme/                  # Shared ApplyMate Design System (matching iOS palette & tokens)
    ├── viewmodel/              # ApplicationViewModel (StateFlow + DI)
    └── ui/                     # Pipeline, Follow-Up Radar, Detail, Editor, Insights, Settings
```

## Download APK
Prebuilt debug APKs with SHA256 checksums are attached on the [Releases](https://github.com/XenchinRyu7/ApplyMate-Android/releases) page.

## Build & Test Locally
- **Requirements**: JDK 17, Android SDK 35 (`minSdk 26`), Gradle 8.11.1 (wrapper included)
- Run unit tests & build APK:
  ```bash
  ./scripts/android-build.sh all
  ```
- Output APK: `app/build/outputs/apk/debug/app-debug.apk`

## Release History
- `v0.1.0` — Clean Architecture Domain, Data persistence, Connectors & JUnit 4 unit tests
- `v0.2.0` — Jetpack Compose UI parity, Anti-Ghosting Radar, Detail Stepper, WhatsApp/Email/Calendar connectors
- `v0.3.0` — Insights Funnel & Portal breakdown, Settings + CSV Import/Export, GitHub Actions CI & APK release
