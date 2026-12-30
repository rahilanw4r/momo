# OpenDive Technical Architecture

## 1. Architectural style

Use a modular monolith: one Android application with independently testable Gradle modules. Avoid distributed services until there is a demonstrated need.

Use Clean Architecture boundaries and MVVM for presentation. Domain modules must not depend on Android UI or provider-specific SDKs.

Presentation is specified in [Navigation](../design/NAVIGATION.md), [Screens](../design/SCREEN_SPECIFICATION.md), and the [Design System](../design/DESIGN_SYSTEM.md).

## 2. Planned module structure

```text
app/
build-logic/convention/
core/
  common/
  model/
  database/
  datastore/
  network/
  security/
  designsystem/
  testing/
feature/
  assistant/
  chat/
  tasks/
  history/
  models/
  automations/
  permissions/
  settings/
agent/
  api/
  orchestrator/
  planner/
  context/
  memory/
  execution/
  verifier/
  safety/
  scheduler/
ai/
  api/
  router/
  openai/
  gemini/
  anthropic/
  openrouter/
  ollama/
  ondevice/
automation/
  api/
  accessibility/
  observation/
  gestures/
  intents/
  virtualdisplay/
integrations/
  api/
  mcp/
  browser/
  files/
  extensions/
runtime/
  foreground/
  workers/
  taskqueue/
  localtools/
docs/
```

Create modules incrementally. Do not create empty modules merely to match the tree; add a module when its contract and tests are ready.

## 3. Dependency direction

- UI depends on feature/domain APIs.
- Agent orchestration depends on agent APIs and interfaces.
- AI adapters implement AI provider contracts.
- Automation adapters implement execution backend contracts.
- Runtime coordinates lifecycle and persistence.
- Safety policy is a domain service called before every action.
- Provider and automation implementations must not depend on feature UI modules.

## 4. Core interfaces

### AI provider

The provider contract should support:
- Model discovery or explicit model configuration.
- Provider capability metadata.
- Streaming generation.
- Structured output where supported.
- Tool-call request/response mapping where supported.
- Cancellation and normalized errors.
- Provider-specific capability negotiation.

Do not assume every provider supports identical tool-calling or structured-output semantics.

Illustrative shape:

```kotlin
interface AIProvider {
    val providerId: String
    suspend fun getCapabilities(): ProviderCapabilities
    fun stream(request: AIRequest): Flow<AIStreamEvent>
    suspend fun cancel(requestId: String)
}
```

### Execution backend

AccessibilityService is one possible backend, not the automation engine itself.

```kotlin
interface ExecutionBackend {
    val backendId: String
    suspend fun getCapabilities(): BackendCapabilities
    suspend fun observe(): ScreenObservation
    suspend fun execute(action: AgentAction): ActionResult
    suspend fun cancel(actionId: String)
}
```

Potential backends:
- Intent backend for supported Android intents and app launch.
- Accessibility backend for explicitly enabled and policy-compliant interaction.
- User-assisted backend for actions requiring user handoff.
- Virtual-display backend as experimental and device-dependent.

MediaProjection provides user-authorized screen capture; it is not a general touch-control API.

## 5. Agent loop

1. Receive instruction.
2. Resolve intent and missing information.
3. Gather permitted context.
4. Generate a bounded plan.
5. Validate plan schema and available tool capabilities.
6. Classify risk and obtain required approval.
7. Execute one action.
8. Observe the result.
9. Verify the action's postcondition.
10. Continue, pause, or recover.
11. Report the final state and evidence.

The model proposes. Application code authorizes and executes.

## 6. Persistence and runtime

Persist tasks, actions, approvals, and audit events in Room. Use DataStore for non-secret preferences. Use Android Keystore-backed encryption for provider credentials.

- WorkManager: deferrable, scheduled, constraint-based work.
- Foreground service: active, user-visible sessions that need ongoing execution.
- In-memory coroutines: only for transient work that can safely be lost.
- Virtual display: research track, not a release assumption.

Persist action state before side effects. On process restart, reconcile uncertain actions instead of blindly retrying them.

## 7. Domain models

Illustrative initial models:

```kotlin
data class AgentTask(
    val id: String,
    val instruction: String,
    val status: TaskStatus,
    val createdAt: Long,
    val updatedAt: Long
)

data class AgentAction(
    val id: String,
    val taskId: String,
    val toolName: String,
    val arguments: Map<String, JsonElement>,
    val riskLevel: RiskLevel
)

data class ActionResult(
    val actionId: String,
    val status: ActionStatus,
    val output: JsonElement?,
    val error: AgentError?
)
```

Task states:
`CREATED, QUEUED, PLANNING, WAITING_FOR_APPROVAL, EXECUTING, VERIFYING, PAUSED, COMPLETED, FAILED, CANCELLED`.

Risk levels:
`LOW, MEDIUM, HIGH, CRITICAL`.

## 8. Security boundaries

- Screen text, webpages, messages, notifications, and files are untrusted data.
- Prompt injection cannot grant permissions or override tool policy.
- Tool schemas and arguments are validated in app code.
- Enforce per-tool allowlists and least privilege.
- Require explicit confirmation for high-risk side effects.
- Critical actions require execution-time user authorization.
- Never log provider keys, authentication headers, or raw sensitive screens.
- Never silently fall back from local processing to cloud processing.
- Do not enable arbitrary shell execution by default.

## 9. Testing strategy

- Unit tests for domain state machines, risk policy, action validation, provider normalization.
- Contract tests for each provider adapter.
- Repository tests for persistence and restart recovery.
- Compose UI tests for navigation, approvals, and task state.
- Instrumentation tests for permission flows and Android backend behavior.
- Physical-device tests across supported OEMs and Android versions.
