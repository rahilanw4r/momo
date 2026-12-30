# Momo Implementation Status

Last updated: 2026-12-30
Branch: `main` (direct development per maintainer instruction)

Status vocabulary: `Not Started` · `In Progress` · `Blocked` · `Implemented` · `Tested` · `Verified`

## Environment audit

| Component | Status | Notes |
|---|---|---|
| Repository | Audited | Specification, ADRs 001–008, design specs, and generated `brand/` SVG + Android VectorDrawables present. No prior Android/Gradle code. |
| Git branch | `main` | Direct development on `main` (no extra branches created). |
| JDK | Java 21.0.13 | `/usr/lib/jvm/java-21-openjdk-amd64` |
| Gradle | Wrapper 8.11.1 | Added in `gradlew`, `gradlew.bat`, `gradle/wrapper/`. |
| Android SDK | `/opt/android-sdk` | Platforms: `android-34`, `android-35`, `android-36`. Build-tools: `33.0.2`, `34.0.0`, `35.0.0`. |
| Physical Android device | Unavailable in VM | Automated build, unit/contract tests, and lint pass; physical-device testing (`Verified`) remains pending. |

## Decisions applied for initial build

- Application ID: `io.github.rahilanw4r.momo` (as proposed in `README.md`)
- `minSdk`: 26 (native adaptive launcher icon support matching `brand/android/res/` without missing API < 26 raster fallbacks)
- `compileSdk` / `targetSdk`: 35
- Gradle wrapper: `8.11.1`, AGP: `8.7.3`, Kotlin: `2.1.0`, KSP: `2.1.0-1.0.29`, Hilt: `2.53.1`, Room: `2.6.1`, OkHttp: `4.12.0`
- No Google Play services or proprietary libraries.

## Milestone tracker

| Milestone | Scope | Status | Build / Test | Notes |
|---|---|---|---|---|
| M0 | Repository audit & foundation plan | Implemented | N/A | Environment & repo audited; this file created. |
| M1 (OD-001..OD-002) | Android Gradle project, version catalog, CI | Tested | `assembleDebug`, `lintDebug` PASS | `app/build/outputs/apk/debug/app-debug.apk` (18 MB). GitHub Actions CI added at `.github/workflows/ci.yml`. |
| M2 (OD-003..OD-004) | Core models, design system, mascot, navigation shell | Tested | `DomainModelsTest` (3/3), `MomoContrastTest` (2/2) PASS | Uses generated `brand/android/res/` VectorDrawables (light + night) and adaptive launcher icons. |
| M3 (OD-005..OD-006, OD-011) | Room persistence, Keystore credential store, Assistant & chat | Implemented | `SecretRedactorTest` (1/1) PASS, `assembleDebug` PASS | Native Android Keystore AES-256-GCM encryption; Room schema for conversations, messages, providers, and tasks; streaming UI with code blocks, copy, stop, and history sheet. |
| M4 (OD-007..OD-010, OD-012) | AIProvider contract, OpenAI & Gemini adapters, model settings | Tested | `OpenAiProviderTest` (3/3), `GeminiProviderTest` (2/2) PASS | Real OkHttp SSE streaming, cancellation, error mapping, live connection test button, masked API key input. No fake AI responses. |
| M5 | Additional providers (Anthropic, OpenRouter, Ollama, on-device) | Not Started | Pending | Next recommended milestone. |
| M6 | Voice input & output | Not Started | Pending | |
| M7 | Persistent task management & queue | Not Started | Pending | Room `agent_tasks` entity foundation exists; UI & queue not built yet. |
| M8 | Agent orchestration & planning | Not Started | Pending | |
| M9 | Tool registry & MCP | Not Started | Pending | |
| M10 | Android automation backends | Not Started | Pending | |
| M11 | Verification, safety & approvals | Not Started | Pending | |
| M12 | Background execution (Foreground service, WorkManager) | Not Started | Pending | |
| M13 | QA, security review, F-Droid & release prep | Not Started | Pending | |

## Latest build & test verification

Command:
```bash
./gradlew :core:model:test :ai:api:test :ai:openai:test :ai:gemini:test :core:designsystem:testDebugUnitTest :core:security:testDebugUnitTest :app:assembleDebug :app:lintDebug
```
Result: `BUILD SUCCESSFUL in 1m 10s`

| Test suite | Tests | Failures | Errors | Skipped |
|---|---|---|---|---|
| `core:model` `DomainModelsTest` | 3 | 0 | 0 | 0 |
| `core:designsystem` `MomoContrastTest` | 2 | 0 | 0 | 0 |
| `core:security` `SecretRedactorTest` | 1 | 0 | 0 | 0 |
| `ai:openai` `OpenAiProviderTest` | 3 | 0 | 0 | 0 |
| `ai:gemini` `GeminiProviderTest` | 2 | 0 | 0 | 0 |

Artifact: `app/build/outputs/apk/debug/app-debug.apk` (18 MB)
Lint report: `app/build/reports/lint-results-debug.html`

## Known issues and remaining work

- Physical-device verification cannot run inside the headless VM; live OpenAI/Gemini API calls with real user keys and Compose UI / Room instrumentation tests have not been executed yet.
- IBM Plex Sans / Mono OFL font TTF files are not yet bundled under `core/designsystem/src/main/res/font/`; system sans/mono fallbacks are used for now.
- Tasks and Automations tabs intentionally show honest "Not available in this build" empty states until their milestones are implemented.
- Name/trademark clearance for "Momo" and v1 artwork license remain open maintainer questions (see `README.md`).

## Next recommended tasks

1. Verify `app-debug.apk` on a physical Android device with real OpenAI and Gemini keys.
2. Bundle IBM Plex Sans and IBM Plex Mono (OFL) font assets into `core:designsystem`.
3. Add Compose UI tests and Room migration/DAO tests.
4. Implement Milestone 5: Ollama-compatible local-network endpoint, OpenRouter, and Anthropic adapters.
