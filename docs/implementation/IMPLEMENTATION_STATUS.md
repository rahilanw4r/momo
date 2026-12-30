# Momo Implementation Status

Last updated: 2026-12-30
Branch: `main` (direct development per maintainer instruction)

Status vocabulary: `Not Started` · `In Progress` · `Blocked` · `Implemented` · `Tested` · `Verified`

## Verification layers

| Layer | Meaning | Current state |
|---|---|---|
| **Automated CI / local JVM verification** | Gradle compiles debug & release variants, runs JVM unit, router & `MockWebServer` contract/regression tests, runs Android Lint, and builds `app-debug.apk`. | **Passing locally** (`39/39` tests, lint clean, 18 MB debug APK). Pushed to GitHub `main`. |
| **Manual Android testing** | Installing the APK on a physical device or emulator, checking UI/navigation/themes, Keystore encryption, and process restart persistence. | **Partially performed on v0.1.0** (surfaced the Gemini `contents is not specified` bug and UI polish feedback — both addressed here; updated build **not yet re-tested on device**). |
| **Live AI API verification** | Sending real requests to OpenAI, Gemini, Anthropic, OpenRouter, or Ollama endpoints. | **Not yet re-verified after fix**. |

Do **not** treat automated CI passing as physical-device or live-API verification.

## Critical bug fix (post-v0.1.0)

- **Root cause of `"GenerateContentRequest.contents: contents is not specified"`:**
  - `ConversationDao.upsert()` used `OnConflictStrategy.REPLACE` (`INSERT OR REPLACE`), which SQLite executes as **`DELETE` + `INSERT`**.
  - `MessageEntity` has `ForeignKey(onDelete = ForeignKey.CASCADE)` pointing to `conversations(id)`.
  - Every time `ChatRepository.upsertMessage()` updated `conversation.updatedAt`, SQLite cascaded the delete and wiped **all messages in that conversation** (including the user message and streaming placeholder).
  - `AssistantViewModel` then read `[]` from Room and sent empty `contents: []` to Gemini (and empty `messages: []` to all other providers).
- **Fixes applied:**
  1. Replaced `ConversationDao.upsert()` with `insert(IGNORE)` + `touch(id, updatedAt)` (`UPDATE conversations SET updatedAt = :updatedAt WHERE id = :id`).
  2. Added defensive non-empty history fallback in `AssistantViewModel`, blank-stream failure handling, and `retryLastUserMessage()`.
  3. Added pre-flight request validation (`modelId` + non-blank messages), `models/` prefix stripping (Gemini), consecutive same-role turn merging (Gemini & Anthropic), leading-assistant stripping (Anthropic), and inline SSE error handling (Gemini).

## Milestone tracker

| Milestone | Scope | Status | Verification |
|---|---|---|---|
| M0 | Repository audit & foundation plan | Implemented | Environment audited; status doc maintained. |
| M1 (OD-001..OD-002, OD-014) | Android Gradle project, version catalog, CI & release workflows | Tested | `assembleDebug`, `lintDebug`, `testDebugUnitTest`, `test` PASS; CI & Release workflows passed on GitHub (`v0.1.0`). |
| M2 (OD-003..OD-004) | Core models, design system, mascot, navigation shell | Tested | `DomainModelsTest` (4/4), `MomoContrastTest` (2/2) PASS. |
| M3 (OD-005..OD-006, OD-011) | Room persistence, Keystore credential store, Assistant & chat | Tested | Fixed CASCADE delete bug; redesigned Assistant UI; `SecretRedactorTest` (3/3), `AssistantTextFormattingTest` (3/3) PASS. |
| M4 (OD-007..OD-010, OD-012) | AIProvider contract, OpenAI & Gemini adapters, model settings | Tested | `OpenAiProviderTest` (7/7), `GeminiProviderTest` (8/8) PASS (`MockWebServer`). |
| M5 (OD-200..OD-201, OD-203 partial) | Anthropic, OpenRouter, Ollama local-network adapter, `ProviderRouter` (ADR-006) | Tested | `AnthropicProviderTest` (4/4), `OpenRouterProviderTest` (1/1), `OllamaProviderTest` (2/2), `ProviderRouterTest` (5/5) PASS. On-device inference runtime not started. |
| M6 | Voice input & output | Not Started | Pending. |
| M7 | Persistent task management & queue | Not Started | Honest planned-lifecycle UI built; no execution engine yet. |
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
Result: `BUILD SUCCESSFUL in 1m 17s` (408 tasks)

| Test suite | Tests | Failures | Errors | Skipped |
|---|---|---|---|---|
| `core:model` `DomainModelsTest` | 4 | 0 | 0 | 0 |
| `core:designsystem` `MomoContrastTest` | 2 | 0 | 0 | 0 |
| `core:security` `SecretRedactorTest` | 3 | 0 | 0 | 0 |
| `ai:api` `ProviderRouterTest` | 5 | 0 | 0 | 0 |
| `ai:openai` `OpenAiProviderTest` | 7 | 0 | 0 | 0 |
| `ai:gemini` `GeminiProviderTest` | 8 | 0 | 0 | 0 |
| `ai:anthropic` `AnthropicProviderTest` | 4 | 0 | 0 | 0 |
| `ai:openrouter` `OpenRouterProviderTest` | 1 | 0 | 0 | 0 |
| `ai:ollama` `OllamaProviderTest` | 2 | 0 | 0 | 0 |
| `app` `AssistantTextFormattingTest` | 3 | 0 | 0 | 0 |
| **Total** | **39** | **0** | **0** | **0** |

Artifact built: `app/build/outputs/apk/debug/app-debug.apk` (18 MB)
Lint report: `app/build/reports/lint-results-debug.html`

## Known gaps and next steps

- **Not yet re-tested on a physical device or emulator** after the CASCADE-delete fix and UI redesign.
- **Live API calls** against real OpenAI, Gemini, Anthropic, OpenRouter, and Ollama servers have not been re-verified yet.
- **Cleartext HTTP for Ollama:** Android blocks unencrypted `http://` by default; `ProviderConfigScreen` displays an explicit warning until a scoped local-network config decision is made.
- **IBM Plex Sans / Mono OFL fonts** are not bundled yet; system sans/mono fallback is used.
- **Next:** Download the latest CI APK (or tag `v0.1.1`) and re-test Gemini chat persistence on device.
