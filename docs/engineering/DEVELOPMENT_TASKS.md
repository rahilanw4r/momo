# Development Task Backlog

## Milestone 1: Foundation

| ID | Task | Completion criteria |
|---|---|---|
| OD-001 | Initialize Android Gradle project | Wrapper, settings, root build, app module, CI build |
| OD-002 | Configure Kotlin and Compose | Pinned versions, SDK levels, convention plugins |
| OD-003 | Create core model modules | Domain types compile and have tests |
| OD-004 | Navigation and design system | Main navigation, theme, reusable components per [Navigation](../design/NAVIGATION.md) and [Design System](../design/DESIGN_SYSTEM.md); [brand resources](../../brand/README.md) wired in |
| OD-005 | Room foundation | Conversation and message persistence |
| OD-006 | Credential security | Keystore-backed encryption and safe storage |
| OD-007 | AIProvider contract | Streaming, capability, error, cancellation types |
| OD-008 | OpenAI adapter | Configurable endpoint/model, streaming tests |
| OD-009 | Gemini adapter | Configurable model, streaming tests |
| OD-010 | Model settings | Add, edit, validate, select provider/model |
| OD-011 | Streaming chat | Render partial output and persist completed messages |
| OD-012 | Error and cancellation | Timeout, offline, invalid key, cancellation states |
| OD-013 | Automated tests | Unit and adapter contract tests |
| OD-014 | CI workflow | Build, test, lint on pull requests and main |
| OD-015 | Developer documentation | Setup, architecture, contribution guide |

## Milestone 2: Android automation

- OD-100 ExecutionBackend API and capability model.
- OD-101 Intent-based app launch backend.
- OD-102 Installed-app discovery with platform-compliant visibility.
- OD-103 Permission onboarding and status.
- OD-104 Screen observation abstraction.
- OD-105 Accessibility feasibility prototype and policy review.
- OD-106 User-assisted action handoff.
- OD-107 Action and observation audit events.

## Milestone 3: Agent core and safety

- OD-120 Typed plan schema and planner.
- OD-121 Tool registry and capability checks.
- OD-122 Execution state machine.
- OD-123 Risk classification policy.
- OD-124 Approval manager and approval UI.
- OD-125 Action verifier and postconditions.
- OD-126 Bounded retry and recovery policy.
- OD-127 Safe pause, resume, and cancellation.
- OD-128 Idempotency and uncertain-side-effect reconciliation.

## Milestone 4: Voice and background

- OD-160 Voice input abstraction.
- OD-161 Text-to-speech abstraction.
- OD-180 Persistent task queue.
- OD-181 User-visible foreground execution.
- OD-182 WorkManager scheduling.
- OD-183 Task notifications and controls.
- OD-240 Virtual-display feasibility spike, separately gated.

## Milestone 5: Local AI and integration

- OD-200 OpenAI-compatible local-network provider.
- OD-201 Ollama endpoint configuration and health checks.
- OD-202 On-device runtime feasibility study.
- OD-203 Model routing and privacy mode.
- OD-220 MCP client architecture and trust model.
- OD-221 MCP tool allowlisting and authorization.
- OD-222 Browser and file integration contracts.

## Milestone 6: Release

- OD-260 Security review.
- OD-261 Privacy data inventory.
- OD-262 Physical-device compatibility matrix.
- OD-263 Performance and battery profiling.
- OD-264 Reproducible build validation.
- OD-265 GitHub release workflow.
- OD-266 F-Droid metadata and inclusion preparation.
