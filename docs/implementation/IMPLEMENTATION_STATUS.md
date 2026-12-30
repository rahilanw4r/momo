# Momo Implementation Status

Last updated: 2026-12-30
Branch: `main` (direct development per maintainer instruction)

Status vocabulary: `Not Started` · `In Progress` · `Blocked` · `Implemented` · `Tested` · `Verified`

## Verification layers

| Layer | Meaning | Current state |
|---|---|---|
| **Automated CI / local JVM verification** | Gradle compiles debug & release variants across `13` modules, runs JVM unit, router, parser, planner, agent, & `MockWebServer` tests, runs Android Lint, and builds `app-debug.apk`. | **Passing locally** (`58/58` tests, lint clean, 19 MB debug APK). |
| **Emulator / screenshot verification** | Running the app inside an Android emulator. | **Not performed** (no `emulator` binary, AVD, or attached device in this headless VM). |
| **Manual physical-device testing** | Testing live API calls, Keystore round-trips, animations, haptics, and keyboard behavior on a real phone. | **Not yet re-performed** on latest `main`. |

## Implemented architecture (`13` Gradle modules)

- **Core:** `core:model`, `core:designsystem`, `core:database` (schema v2 with non-destructive `MIGRATION_1_2`), `core:datastore`, `core:security`
- **AI providers:** `ai:api` (incl. `ProviderRouter`), `ai:openai`, `ai:gemini`, `ai:anthropic` (`2026-10-21` + Bearer), `ai:openrouter`, `ai:ollama`
- **Agent runtime:** `agent:core`
  - Contracts: `Agent`, `Planner`, `TaskExecutor`, `Tool`, `ToolRegistry`, `ApprovalManager`, `ExecutionPolicy`, `TaskRepository`, `ExecutionObserver`.
  - `LlmPlanner`: provider-independent LLM-driven planner using `AIProvider.stream()`; extracts JSON (incl. fenced blocks), validates step count, rejects unknown tools and non-scalar arguments, ignores any model-supplied risk level, and never executes tools directly.
  - Safe implementations: `DefaultToolRegistry`, `DefaultExecutionPolicy` (risk enforced strictly outside the AI model), `InMemoryApprovalManager` (SHA-256 argument binding, expiry TTL, replay prevention), `InMemoryTaskRepository`, `RecordingExecutionObserver`, `DefaultTaskExecutor` (populates canonical sorted `argumentsJson`, `reason`, and step callbacks).
  - Built-in reversible tools: `CalculatorTool` (`ExprParser`, zero `ScriptEngine`/shell) and `TextTransformTool`.
  - Uncertain side-effect protection: non-idempotent tool failures transition to `PAUSED` (`PauseReason.UNCERTAIN_SIDE_EFFECT`) instead of blindly retrying.
  - Critical risk actions (`RiskLevel.CRITICAL`) are always denied autonomous execution.
- **Database (`core:database` v2):**
  - Tables: `conversations`, `messages`, `provider_configs`, `agent_tasks`, `task_steps`, `approval_requests`, `task_audit_events`.
  - Non-destructive `MIGRATION_1_2` adds `task_steps`, `approval_requests`, and `task_audit_events` with `ForeignKey(onDelete = CASCADE)` to `agent_tasks`.
  - `AgentTaskDao` uses `INSERT OR IGNORE` + explicit `UPDATE` queries (`updateState`) to prevent SQLite `INSERT OR REPLACE` cascade deletions.
- **App (`app`):**
  - `AgentModule` (Hilt DI): registers `CalculatorTool`, `TextTransformTool`, `DefaultExecutionPolicy`, `RoomApprovalManager`, and `RoomTaskRepository`.
  - `RoomTaskRepository`: persists tasks, ordered plan steps, and `SecretRedactor`-sanitized audit events.
  - `RoomApprovalManager`: persists argument-bound approval requests with SHA-256 fingerprint verification, 15-minute expiry TTL, one-shot decisions (no replay), and unconditional `CRITICAL` risk denial.
  - `AgentRunner`: coordinates task creation -> `LlmPlanner` planning -> validated step persistence -> `DefaultTaskExecutor` execution -> approval decisions -> safe resumption (skipping already-completed steps) -> cancellation.
  - `AssistantScreen` / `AssistantViewModel`: keeps ordinary chat separate; shows a compact `"Run as task"` chip above the composer when enabled with non-blank input to explicitly launch an agent task and open `TaskDetailsScreen`.
  - `TasksScreen`, `TaskDetailsScreen`, `ApprovalScreen`: real persisted tasks with click-to-open details, chronological redacted audit timeline, step statuses/outputs, pending approval banner, and dedicated approval screen showing exact tool ID, canonical monospace arguments, risk badge, reason, expiry timestamp, and Approve / Reject / Cancel task controls.
  - Upgraded `MarkdownParser.kt` & renderer: headings, paragraphs, bullet/numbered lists, blockquotes, horizontal rules, horizontally scrollable tables, fenced code blocks with language labels, multi-language syntax highlighting, and a 12,000-character plain fallback guard.

## Latest automated verification

Command: `./gradlew testDebugUnitTest test lintDebug assembleDebug --no-daemon`
Result: `BUILD SUCCESSFUL in 1m 59s` (412 tasks, exit code `0`)

| Test suite | Tests | Failures | Errors | Skipped |
|---|---|---|---|---|
| `agent:core` `AgentCoreTest` | 10 | 0 | 0 | 0 |
| `agent:core` `LlmPlannerTest` | 5 | 0 | 0 | 0 |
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
| **Total** | **58** | **0** | **0** | **0** |

Artifact: `app/build/outputs/apk/debug/app-debug.apk` (19 MB)
Lint report: `app/build/reports/lint-results-debug.html`

## Background execution strategy & remaining limitations

- **Current execution model:** `AgentRunner` executes inside a `SupervisorJob` coroutine scope (`Dispatchers.IO`) while the app process is alive. All task states, plan steps, approval requests, and audit events are persisted in Room v2 so tasks and history survive process recreation and can be resumed (skipping already-completed steps).
- **Not yet implemented:** `WorkManager` deferrable execution, Android `ForegroundService` with ongoing notification and notification-action cancellation, MCP client (trust/allowlisting design only — no arbitrary external servers connected), Android automation backends, voice input/output, and on-device inference.
- **External raster mascot images:** Not present in this environment; generated vector artwork from `brand/tools/generate.py` remains active.
- **Bundled IBM Plex Sans / Mono OFL fonts:** Not yet added; system sans/mono fallbacks active.
- **Local-network HTTP (Ollama):** Android blocks cleartext `http://` by default.
