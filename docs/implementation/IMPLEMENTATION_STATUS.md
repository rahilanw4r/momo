# Momo Implementation Status

Last updated: 2026-12-30
Branch: `main` (direct development per maintainer instruction)

Status vocabulary: `Not Started` · `In Progress` · `Blocked` · `Implemented` · `Tested` · `Verified`

## Verification layers

| Layer | Meaning | Current state |
|---|---|---|
| **Automated CI / local JVM verification** | Gradle compiles debug & release variants across `13` modules, runs JVM unit, router, parser, agent, & `MockWebServer` tests, runs Android Lint, and builds `app-debug.apk`. | **Passing locally** (`50/50` tests, lint clean, 19 MB debug APK). |
| **Emulator / screenshot verification** | Running the app inside an Android emulator. | **Not performed** (no `emulator` binary, AVD, or attached device in this headless VM). |
| **Manual physical-device testing** | Testing live API calls, Keystore round-trips, animations, haptics, and keyboard behavior on a real phone. | **Not yet re-performed** on latest `main`. |

## Implemented architecture (`13` Gradle modules)

- **Core:** `core:model`, `core:designsystem`, `core:database`, `core:datastore`, `core:security`
- **AI providers:** `ai:api` (incl. `ProviderRouter`), `ai:openai`, `ai:gemini`, `ai:anthropic` (`2026-10-21` + Bearer), `ai:openrouter`, `ai:ollama`
- **Agent runtime:** `agent:core`
  - Contracts: `Agent`, `Planner`, `TaskExecutor`, `Tool`, `ToolRegistry`, `ApprovalManager`, `ExecutionPolicy`, `TaskRepository`, `ExecutionObserver`.
  - Safe implementations: `DefaultToolRegistry`, `DefaultExecutionPolicy` (risk enforced strictly outside the AI model), `InMemoryApprovalManager` (SHA-256 argument binding), `InMemoryTaskRepository`, `RecordingExecutionObserver`, `DefaultTaskExecutor`.
  - Built-in reversible tools: `CalculatorTool` (`ExprParser`, zero `ScriptEngine`/shell) and `TextTransformTool`.
  - Uncertain side-effect protection: non-idempotent tool failures transition to `PAUSED` (`PauseReason.UNCERTAIN_SIDE_EFFECT`) instead of blindly retrying.
  - Critical risk actions (`RiskLevel.CRITICAL`) are always denied autonomous execution.
- **App:** `app`
  - `RoomTaskRepository` backed by existing `agent_tasks` table (no schema migration required).
  - `TasksViewModel` & `TasksScreen`: displays real persisted tasks with `StatusPill`, cancel & clear-finished actions; shows honest empty state when zero tasks exist.
  - Upgraded `MarkdownParser.kt` & renderer: headings, paragraphs, bullet/numbered lists, blockquotes, horizontal rules, horizontally scrollable tables, fenced code blocks with language labels, multi-language syntax highlighting (`kotlin`, `java`, `javascript`/`js`, `typescript`/`ts`, `python`/`py`, `json`, `xml`/`html`, `css`, `bash`/`sh`, `sql`, `yaml`/`yml`, plus plain fallback), and a 12,000-character plain fallback guard.
  - Bug caught & fixed by tests: `HORIZONTAL_RULE_REGEX` invalid backreference inside character class.

## Latest automated verification

Command: `./gradlew testDebugUnitTest test lintDebug assembleDebug`
Result: `BUILD SUCCESSFUL in 49s` (412 tasks, exit code `0`)

| Test suite | Tests | Failures | Errors | Skipped |
|---|---|---|---|---|
| `agent:core` `AgentCoreTest` | 7 | 0 | 0 | 0 |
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
| `app` `MarkdownParserTest` | 4 | 0 | 0 | 0 |
| **Total** | **50** | **0** | **0** | **0** |

Artifact: `app/build/outputs/apk/debug/app-debug.apk` (19 MB)
Lint report: `app/build/reports/lint-results-debug.html`

## Still planned / remaining limitations

- **External raster mascot images:** Not present in this environment; generated vector artwork from `brand/tools/generate.py` remains active.
- **Not yet connected end-to-end:** LLM-driven `Planner` implementation, approval prompt UI screen, WorkManager/Foreground service background runner, MCP client, Android automation backends, voice input/output, and on-device inference.
- **Bundled IBM Plex Sans / Mono OFL fonts:** Not yet added; system sans/mono fallbacks active.
- **Local-network HTTP (Ollama):** Android blocks cleartext `http://` by default.
