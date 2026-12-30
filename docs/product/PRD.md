# Momo Product Requirements Document

## 1. Product summary

Momo is an open-source personal AI agent for Android: a friendly companion that answers questions and gets things done. It accepts natural-language or voice instructions, builds a plan, uses approved tools and Android interaction backends, verifies outcomes, and reports what happened.

## 2. Problem

Mobile users can ask AI systems for advice, but completing multi-step tasks across Android apps often requires manual navigation, repetitive input, and context switching. Existing automation approaches can be fragile, opaque, or tied to one model or execution mechanism.

Momo aims to combine agent reasoning with controlled, observable Android execution.

## 3. Product principles

- User control over model, permissions, data flow, and execution.
- Reliable execution over impressive demos.
- Explicit action state and transparent task reporting.
- Model independence and replaceable execution backends.
- Security and privacy built into the architecture.
- Honest disclosure of Android platform limitations.

## 4. Target users

- Android power users who want to automate repetitive workflows.
- Developers experimenting with mobile agents and local AI.
- Privacy-conscious users who want local inference options.
- Open-source contributors building tools and integrations.

## 5. Core user journeys

### 5.1 Ask and execute
1. User enters or speaks an instruction.
2. The app identifies intent and missing information.
3. The planner creates a structured plan.
4. The app validates proposed tools and actions.
5. The user approves actions when required.
6. The execution backend performs supported actions.
7. The verifier checks observable postconditions.
8. The app reports completed, failed, and skipped steps.

### 5.2 Choose an AI model
1. User configures a cloud provider, local network endpoint, or on-device model.
2. The app checks endpoint/model availability where possible.
3. User selects the model or routing policy.
4. The app displays the processing destination for the active task.
5. Sensitive tasks never silently fall back to a remote provider.

### 5.3 Pause and recover
1. User pauses or cancels a task.
2. The runtime records the task and action state.
3. The app determines whether an action may already have caused an external side effect.
4. Recovery resumes only from a safe checkpoint.
5. Non-idempotent actions are not blindly retried.

## 6. Functional requirements

### Assistant
- FR-001: Support text-based instructions.
- FR-002: Provide streaming responses.
- FR-003: Persist conversations.
- FR-004: Support cancellation.
- FR-005: Design voice input and output behind replaceable interfaces.

### AI providers
- FR-010: Define a provider-independent API.
- FR-011: Support provider capability discovery.
- FR-012: Support OpenAI and Gemini adapters in the first milestone.
- FR-013: Design adapters for Anthropic and OpenRouter.
- FR-014: Support an OpenAI-compatible local-network endpoint.
- FR-015: Add an on-device inference adapter when runtime and hardware support are validated.
- FR-016: Do not silently change a local-only task to cloud processing.

### Agent execution
- FR-020: Represent tasks and actions as typed domain objects.
- FR-021: Validate every action before execution.
- FR-022: Support observe, plan, execute, verify, and report phases.
- FR-023: Persist task lifecycle and action results.
- FR-024: Support pause, resume, and cancellation where safe.
- FR-025: Use bounded retries and explicit recovery rules.

### Android automation
- FR-030: Define an execution-backend interface.
- FR-031: Implement supported intent-based operations.
- FR-032: Evaluate AccessibilityService integration with clear consent and policy compliance.
- FR-033: Evaluate user-authorized screen observation.
- FR-034: Treat virtual-display execution as experimental and device-dependent.

### Safety and privacy
- FR-040: Classify action risk.
- FR-041: Require approvals based on risk.
- FR-042: Keep policy enforcement outside the AI model.
- FR-043: Protect provider credentials.
- FR-044: Redact sensitive diagnostic data.
- FR-045: Make data retention and deletion controls part of release readiness.

## 7. Non-functional requirements

- NFR-001: Provider failures must be surfaced as actionable errors.
- NFR-002: Long-running work must expose current state and cancellation where feasible.
- NFR-003: Persisted tasks must survive ordinary process recreation.
- NFR-004: Secrets must not be stored in plaintext preferences or logs.
- NFR-005: Core state transitions and safety policy must be unit-testable.
- NFR-006: UI must communicate permissions and execution state clearly.
- NFR-007: Network and model operations must be cancellable.
- NFR-008: Build and dependency versions must be reproducible and documented.

## 8. Risk model

| Level | Examples | Default policy |
|---|---|---|
| Low | Open app, scroll, search | May execute within granted scope |
| Medium | Fill a form, change a non-sensitive setting | Contextual confirmation or policy gate |
| High | Send a message, publish content, delete a file | Explicit confirmation |
| Critical | Payment, financial transaction, security change | No autonomous execution; execution-time authorization |

Risk is contextual. The same UI gesture can have different consequences depending on the screen and target.

## 9. Out of scope for the first milestone

- Fully autonomous cross-app workflows.
- Unrestricted hidden background UI control.
- Production virtual-display automation.
- General arbitrary shell execution.
- Public extension marketplace.
- Guaranteed Google Play distribution.
- Claiming F-Droid acceptance before review.

## 10. Release acceptance

A release must distinguish implemented and experimental capabilities, disclose permission requirements, pass automated tests, receive physical-device validation, and include an updated privacy and security review.
