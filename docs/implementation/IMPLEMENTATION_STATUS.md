# Momo Implementation Status

Last updated: 2026-12-30
Branch: `main` (direct development per maintainer instruction)

Status vocabulary: `Not Started` · `In Progress` · `Blocked` · `Implemented` · `Tested` · `Verified`

## Verification layers

| Layer | Meaning | Current state |
|---|---|---|
| **Automated CI / local JVM verification** | Gradle compiles debug & release variants, runs JVM unit, router & `MockWebServer` contract tests, runs Android Lint, and builds `app-debug.apk`. | **Passing locally** (`34/34` unit/contract/router tests, lint clean, 18 MB debug APK). GitHub Actions workflow ready once pushed. |
| **Manual Android testing** | Installing the APK on a physical device or emulator, checking UI/navigation/themes, Keystore encryption, and process restart persistence. | **Not yet performed** (no device/emulator in the build environment). |
| **Live AI API verification** | Sending real requests to OpenAI, Gemini, Anthropic, OpenRouter, or Ollama endpoints. | **Not yet performed**. |

Do **not** treat automated CI passing as physical-device or live-API verification.

## Milestone tracker

| Milestone | Scope | Status | Verification |
|---|---|---|---|
| M0 | Repository audit & foundation plan | Implemented | Environment audited; status doc maintained. |
| M1 (OD-001..OD-002, OD-014) | Android Gradle project, version catalog, CI & release workflows | Tested | `assembleDebug`, `lintDebug`, `testDebugUnitTest`, `test` PASS; YAML validated with `yq`. |
| M2 (OD-003..OD-004) | Core models, design system, mascot, navigation shell | Tested | `DomainModelsTest` (4/4), `MomoContrastTest` (2/2) PASS. |
| M3 (OD-005..OD-006, OD-011) | Room persistence, Keystore credential store, Assistant & chat | Tested | `SecretRedactorTest` (3/3), `AssistantTextFormattingTest` (3/3) PASS. |
| M4 (OD-007..OD-010, OD-012) | AIProvider contract, OpenAI & Gemini adapters, model settings | Tested | `OpenAiProviderTest` (6/6), `GeminiProviderTest` (5/5) PASS (`MockWebServer`). |
| M5 (OD-200..OD-201, OD-203 partial) | Anthropic, OpenRouter, Ollama local-network adapter, `ProviderRouter` (ADR-006) | Tested | `AnthropicProviderTest` (3/3), `OpenRouterProviderTest` (1/1), `OllamaProviderTest` (2/2), `ProviderRouterTest` (5/5) PASS. On-device inference runtime not started. |
| M6 | Voice input & output | Not Started | Pending. |
| M7 | Persistent task management & queue | Not Started | Room `agent_tasks` entity foundation exists; UI & queue not built yet. |
| M8 | Agent orchestration & planning | Not Started | Pending. |
| M9 | Tool registry & MCP | Not Started | Pending. |
| M10 | Android automation backends | Not Started | Pending. |
| M11 | Verification, safety & approvals | Not Started | Pending. |
| M12 | Background execution (Foreground service, WorkManager) | Not Started | Pending. |
| M13 | QA, security review, F-Droid & release prep | Not Started | Pending. |

## Latest automated verification

Command (matches `.github/workflows/ci.yml`):
```bash
./gradlew testDebugUnitTest test lintDebug assembleDebug
```
Result: `BUILD SUCCESSFUL in 1m 10s` (408 tasks)

| Test suite | Tests | Failures | Errors | Skipped |
|---|---|---|---|---|
| `core:model` `DomainModelsTest` | 4 | 0 | 0 | 0 |
| `core:designsystem` `MomoContrastTest` | 2 | 0 | 0 | 0 |
| `core:security` `SecretRedactorTest` | 3 | 0 | 0 | 0 |
| `ai:api` `ProviderRouterTest` | 5 | 0 | 0 | 0 |
| `ai:openai` `OpenAiProviderTest` | 6 | 0 | 0 | 0 |
| `ai:gemini` `GeminiProviderTest` | 5 | 0 | 0 | 0 |
| `ai:anthropic` `AnthropicProviderTest` | 3 | 0 | 0 | 0 |
| `ai:openrouter` `OpenRouterProviderTest` | 1 | 0 | 0 | 0 |
| `ai:ollama` `OllamaProviderTest` | 2 | 0 | 0 | 0 |
| `app` `AssistantTextFormattingTest` | 3 | 0 | 0 | 0 |
| **Total** | **34** | **0** | **0** | **0** |

Artifact built: `app/build/outputs/apk/debug/app-debug.apk` (18 MB)
Lint report: `app/build/reports/lint-results-debug.html`

## Workflows

- **CI (`.github/workflows/ci.yml`):** Runs on every push and pull request to `main`. Executes `testDebugUnitTest test`, `lintDebug`, and `assembleDebug`. Uploads `momo-debug-apk` (`retention-days: 14`, fails if missing) and `momo-lint-report` (`retention-days: 14`). Uses least-privilege `contents: read`.
- **Release (`.github/workflows/release.yml`):** Triggered **only** by pushing a version tag matching `v*` (e.g., `v0.1.0`). Does **not** run on ordinary commits. Runs tests, lint, and debug APK build, generates a SHA-256 checksum, and publishes a GitHub pre-release with `momo-<tag>-debug.apk` and installation instructions.

## How to download and install the APK

### Option A: From a GitHub Actions CI run
1. Push commits to `main` and open **Actions → Android CI** on GitHub.
2. Open the latest green workflow run.
3. Under **Artifacts**, download **`momo-debug-apk`** (retained for 14 days).
4. Unzip the archive to obtain `app-debug.apk`.
5. Transfer it to an Android 8.0 (API 26) or newer device, open it, and allow installation from your browser or file manager if prompted.

### Option B: From a tagged GitHub Release
1. Push a version tag when ready, for example:
   ```bash
   git tag v0.1.0
   git push origin v0.1.0
   ```
2. Wait for the **Release** workflow to finish under **Actions**.
3. Open **Releases** on GitHub, download `momo-v0.1.0-debug.apk`, optionally verify the SHA-256 checksum listed in the release notes, and install it on your device.

## How to configure API keys safely for live testing

1. Never put API keys in source files, Gradle files, GitHub workflow files, issues, or committed configuration.
2. After installing Momo on your Android device, open **Settings → AI providers → +**.
3. Choose **OpenAI**, **Gemini**, **Anthropic**, **OpenRouter**, or **Ollama (Local)**, enter your key if required (masked by default with a reveal toggle), optionally tap **Test connection**, and tap **Save**.
4. Keys are encrypted at rest with a non-exportable AES-256-GCM key in Android Keystore (`momo_credentials_aes_gcm`). App backups are disabled (`android:allowBackup="false"`), and diagnostic errors pass through `SecretRedactor`.
5. Note on **Ollama / local-network HTTP**: Android blocks cleartext `http://` by default. `ProviderConfigScreen` displays a warning for `http://` URLs; use HTTPS or a reverse proxy on your LAN until a scoped local-network configuration decision is finalized.
6. To remove a key later, delete the provider in **Settings → AI providers**, or wipe everything under **Settings → Privacy & data → Delete all data and encrypted keys**.

## Known gaps and next steps

- **Not yet tested on a device or emulator:** onboarding flow, Room persistence across process restarts, Android Keystore round-trip, streaming UI rendering, and dark/light theme visuals.
- **Not yet tested against live APIs:** real OpenAI, Gemini, Anthropic, OpenRouter, and Ollama servers.
- **Assets & legal:** IBM Plex Sans / Mono OFL fonts are not bundled yet (system sans/mono fallback is active); "Momo" trademark clearance and v1 artwork license remain open maintainer questions.
- **Ready for `v0.1.0` pre-release:** Push `main` to GitHub, verify the **Android CI** workflow passes, then tag `v0.1.0` to trigger the **Release** workflow and generate the downloadable APK.
