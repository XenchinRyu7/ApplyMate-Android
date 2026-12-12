# ApplyMate Android — Roadmap (Kotlin + Jetpack Compose)

Android companion/parity untuk **ApplyMate iOS** dengan Clean Architecture dan Design System identik (Apple-HIG calm surfaces di atas Material 3, zero AI slop).

> Aturan kerja: [RULES.md](RULES.md)

| Phase | Fokus | Target Version | Status |
|---|---|---|---|
| **Phase 0** | Standalone repo init, Gradle + Compose SDK 35 scaffold, rules | — | ✅ Done |
| **Phase 1** | Clean Architecture Domain (`Entities`, `Repositories`, `UseCases`), Data (`JsonApplicationRepository`, `JobMetadataFetcher`, `DataPortability`) & JUnit 4 unit tests | `v0.1.0` | 🔄 Next |
| **Phase 2** | Matching Design System (`Theme.kt`, `Components.kt`), Pipeline UI, Anti-Ghosting Radar, Detail Stepper, Editor Sheet & Follow-Up Composer (WhatsApp/Email/Calendar) | `v0.2.0` | ⏳ Pending |
| **Phase 3** | Insights Funnel Chart, Settings (Anti-Ghosting thresholds + CSV Import/Export), GitHub Actions Android CI, APK build & Public Release | `v0.3.0` | ⏳ Pending |
