# ApplyMate for Android

Native Android job & internship application tracker built with **Kotlin**, **Jetpack Compose**, and **Clean Architecture** — designed with visual and feature parity alongside [ApplyMate for iOS](https://github.com/XenchinRyu7/ApplyMate).

## Features
- **Calm, Focused Pipeline UI**: Track applications across `Saved → Applied → Assessment → Interview → Offer` with swipe-to-advance/delete, search, status filters, 5-step interactive stage stepper, and activity timelines.
- **Anti-Ghosting Radar**: Automatically highlights silent applications past your configurable follow-up window (default 7 days) or likely ghosted threshold (14 days).
- **Multi-App Connectors**:
  - Smart URL parser & live OpenGraph metadata fetcher for **LinkedIn, Glints, JobStreet, Kalibrr, Dealls, Indeed, Wellfound, Greenhouse, Lever, and Workday** + **Clipboard Smart Banner**.
  - Bilingual (**Bahasa Indonesia & English**) Follow-Up Composer launching directly into **WhatsApp (`wa.me`)** or **Email (`mailto:`)** with automatic timeline logging.
  - Native **Calendar** event launch & **`.ics` RFC 5545** share export + **CSV Import/Export** (Notion / Google Sheets / Excel compatible).
- **Insights & Settings**: Pipeline conversion funnel chart, portal effectiveness breakdown, and customizable Anti-Ghosting thresholds.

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

## Requirements
- Android Studio Ladybug+ / JDK 17 / Android SDK 35 (minSdk 26)
- Build & test: `./scripts/android-build.sh all`
