# ApplyMate Android — Engineering Rules & Git Workflow

Standar pengembangan **ApplyMate for Android** (Kotlin + Jetpack Compose) yang sejajar 1:1 dengan [ApplyMate iOS](https://github.com/XenchinRyu7/ApplyMate).

## 1. Branching & Versioning
- `main`: Branch production — hanya menerima merge dari `develop`, setiap rilis diberi annotated SemVer tag (`v0.1.0`, `v0.2.0`, `v0.3.0`, …).
- `develop`: Branch integrasi fitur.
- `feat/<phase-or-feature>`: Branch kerja per phase.

## 2. Atomic Micro-Commits (Conventional Commits)
- 1 komponen/fitur logis = 1 commit terpisah (`chore(gradle)`, `feat(domain)`, `feat(data)`, `test(core)`, `feat(ui)`, `feat(insights)`, `ci(android)`).
- Setiap commit kode Kotlin wajib lulus `./gradlew :app:testDebugUnitTest :app:assembleDebug` (no red commits).

## 3. Clean Architecture & Design System Parity (Zero AI Slop)
- **Clean Architecture Wajib (`domain` / `data` / `presentation` / `app`)**:
  - `domain/` (`entities`, `repositories`, `usecases`): pure Kotlin + `java.time`, tanpa import Android/Compose.
  - `data/` (`repositories`, `connectors`): implementasi repository JSON + OpenGraph fetcher + Calendar `.ics` & CSV portability.
  - `presentation/` (`theme`, `viewmodel`, `ui`): Compose Material 3 dengan palette & spacing identik iOS (`#F2F2F7` canvas, `#FFFFFF` surface, `#3D54C7` accent, tabular numerals `tnum`, hairline borders, zero neon gradient slop).
  - `app/`: Composition Root (`AppContainer`, `MainActivity`).
