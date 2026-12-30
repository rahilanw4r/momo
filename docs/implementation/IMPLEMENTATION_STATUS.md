# Momo Implementation Status

Last updated: 2026-12-30
Branch: `main` (direct development per maintainer instruction)

Status vocabulary: `Not Started` · `In Progress` · `Blocked` · `Implemented` · `Tested` · `Verified`

## Verification layers

| Layer | Meaning | Current state |
|---|---|---|
| **Automated CI / local JVM verification** | Gradle compiles debug & release variants across `13` modules, runs JVM unit, router, parser, planner, recovery, notification, agent, & `MockWebServer` tests, runs Android Lint, and builds `app-debug.apk`. | **Passing locally** (`68/68` tests, lint clean, 19 MB debug APK). |
| **Emulator / screenshot verification** | Running the app inside an Android emulator. | **Not performed** (no `emulator` binary, AVD, or attached device in this headless VM). |
| **Manual physical-device testing** | Testing live API calls, WorkManager execution, notification permission prompts, process-death recovery, Keystore round-trips, animations, haptics, and keyboard behavior on a real phone. | **Not yet re-performed** on latest `main`. |

## Implemented architecture (`13` Gradle modules)

- **Core:** `core:model`, `core:designsystem`, `core:database` (schema v3 with non-destructive `MIGRATION_1_2` and `MIGRATION_2_3`), `core:datastore`, `core:security`
- **AI providers:** `ai:api` (incl. `ProviderRouter`), `ai:openai`, `ai:gemini`, `ai:anthropic` (`2026-10-21` + Bearer), `ai:openrouter`, `ai:ollama`
- **Agent runtime:** `agent:core`
  - Contracts: `Agent`, `Planner`, `TaskExecutor`, `Tool`, `ToolRegistry`, `ApprovalManager`, `ExecutionPolicy`, `TaskRepository`, `ExecutionObserver`.
  - `LlmPlanner`: provider-independent LLM-driven planner using `AIProvider.stream()`; strict JSON extraction & validation, ignores any model-supplied risk level, never executes tools directly.
  - `TaskRecoveryPolicy`: pure deterministic recovery engine (`SKIP_ALREADY_TERMINAL`, `SKIP_OWNED_BY_OTHER`, `WAIT_FOR_APPROVAL`, `EXPIRE_STALE_APPROVAL`, `RESUME_PLANNING`, `RESUME_SAFE_STEP`, `PAUSE_UNCERTAIN_SIDE_EFFECT`).
  - Safe implementations: `DefaultToolRegistry`, `DefaultExecutionPolicy`, `InMemoryApprovalManager` (SHA-256 argument binding, expiry TTL, replay prevention), `InMemoryTaskRepository`, `RecordingExecutionObserver`, `DefaultTaskExecutor`.
  - Built-in reversible tools: `CalculatorTool` (`ExprParser`, zero `ScriptEngine`/shell) and `TextTransformTool`.
  - Critical risk actions (`RiskLevel.CRITICAL`) are always denied autonomous execution.
- **Database (`core:database` v3):**
  - Tables: `conversations`, `messages`, `provider_configs`, `agent_tasks` (with `ownerId`, `leaseExpiresAt`, `attemptCount`, `providerId` added via `MIGRATION_2_3`), `task_steps`, `approval_requests`, `task_audit_events`.
  - Atomic SQLite lease queries: `claimLease(...)` and `releaseLease(...)` prevent concurrent duplicate worker execution while guaranteeing expired leases can recover after process death.
- **Background execution & notifications (`app`):**
  - `AgentTaskWorker` (`androidx.work:work-runtime-ktx:2.10.0`): unique WorkManager work per task (`momo-task-$taskId`, `ExistingWorkPolicy.KEEP`), `NetworkType.CONNECTED` constraint for planning, exponential backoff (15s), delegates all state validation & execution to `AgentRunner` via Hilt `@EntryPoint`.
  - `AgentRunner`: Room is the single source of truth; workers always re-read Room, evaluate `TaskRecoveryPolicy`, claim an atomic lease, skip already-completed steps, and release the lease in `finally`.
  - `MomoApplication.onCreate()`: runs lightweight `recoverOnStartup()` pass for non-terminal tasks with expired/absent leases.
  - `TaskNotificationFormatter` & `TaskNotificationManager`: `IMPORTANCE_LOW` channel (`momo_tasks`), `POST_NOTIFICATIONS` permission check + `SecurityException` guard, `VISIBILITY_PRIVATE` lock-screen privacy, `SecretRedactor` sanitization, `Cancel` action via non-exported `TaskCancelReceiver` (`goAsync()`). **No notification Approve button** — tapping opens Momo for explicit `ApprovalScreen` review.
- **UI (`app`):**
  - `AssistantScreen` / `AssistantViewModel`: keeps ordinary chat separate; compact `"Run as task"` chip explicitly submits agent tasks via WorkManager.
  - `TasksScreen`, `TaskDetailsScreen` (now displaying real `completed/total` step count, `Attempt N`, and live worker lease status), `ApprovalScreen` (SHA-256 argument binding, expiry, `CRITICAL` denial).

## Latest automated verification

Command: `./gradlew testDebugUnitTest test lintDebug assembleDebug --no-daemon`
Result: `BUILD SUCCESSFUL in 1m 35s` (412 tasks, exit code `0`)

| Test suite | Tests | Failures | Errors | Skipped |
|---|---|---|---|---|
| `agent:core` `AgentCoreTest` | 10 | 0 | 0 | 0 |
| `agent:core` `LlmPlannerTest` | 5 | 0 | 0 | 0 |
| `agent:core` `TaskRecoveryPolicyTest` | 7 | 0 | 0 | 0 |
| `core:model` `DomainModelsTest` | 4 | 0 | 0 | 0 |
| `core:designsystem` `MomoContrastTest` | 2 | 0 | 0 | 0 |
| `core:security` `SecretRedactorTest` | 3 | 0 | 0 | 0 |
| `ai:api` `ProviderRouterTest` | 5 | 0 | 0 | 0 |
| `ai:openai` `OpenAiProviderTest` | 7 | 0 | 0 | 0 |
| `ai:gemini` `GeminiProviderTest` | 8 | 0 | 0 | 0 |
| `ai:anthropic` `AnthropicProviderTest` | 4 | 0 | 0 | 0 |
| `ai:openrouter` `OpenRouterProviderTest` | 1 | 0 | 0 | 0 |
| `ai:ollama` `OllamaProviderTest` | 2 | 0 | 0 | 0 |
| `app` `TaskNotificationFormatterTest` | 3 | 0 | 0 | 0 |
| `app` `AssistantTextFormattingTest` | 3 | 0 | 0 | 0 |
| `app` `MarkdownParserTest` | 4 | 0 | 0 | 0 |
| **Total** | **68** | **0** | **0** | **0** |

Artifact: `app/build/outputs/apk/debug/app-debug.apk` (19 MB)
Lint report: `app/build/reports/lint-results-debug.html`

## Honest limitations & remaining work

- **Emulator / physical device testing:** Not performed in this headless VM (no emulator binary, AVD, or attached device).
- **WorkManager guarantees:** WorkManager handles deferrable/persistent execution and process restarts, but Android does not guarantee immediate start under Doze/battery restrictions.
- **ForegroundService:** Not yet added; reserved for future long-running user-visible operations that genuinely require immediate continuous execution.
- **Deep-link extra handling:** Task notifications pass `EXTRA_TASK_ID` to `MainActivity`; full navigation directly to `TaskDetailsRoute` from a cold-started notification tap can be wired next.
- **MCP / Android automation / voice / on-device inference:** Planned, not yet implemented.
- **Bundled IBM Plex fonts & external raster mascot assets:** Still using system sans/mono fallbacks and generated VectorDrawables.
- **Local-network HTTP (Ollama):** Android blocks cleartext `http://` by default.
