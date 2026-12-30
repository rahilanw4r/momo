# Momo Roadmap

This roadmap is a plan, not a statement that these features are already implemented.

## Milestone 1: Android foundation

Deliverable: installable Android app with configurable AI chat.

- [ ] OD-001 Create Android repository and Gradle configuration.
- [ ] OD-002 Configure Kotlin, Compose, version catalog, and SDK levels.
- [ ] OD-003 Create core common and domain model modules.
- [ ] OD-004 Create app navigation, design system, and Momo brand resources.
- [ ] OD-005 Implement Room persistence foundation.
- [ ] OD-006 Implement encrypted provider credential storage.
- [ ] OD-007 Define the AIProvider contract.
- [ ] OD-008 Implement OpenAI adapter.
- [ ] OD-009 Implement Gemini adapter.
- [ ] OD-010 Implement model selection and configuration.
- [ ] OD-011 Implement streaming chat.
- [ ] OD-012 Handle provider errors, timeouts, and cancellation.
- [ ] OD-013 Add unit and integration tests.
- [ ] OD-014 Add GitHub Actions CI.
- [ ] OD-015 Complete setup and contribution documentation.

Acceptance:
- App installs and launches on the declared supported Android range.
- Navigation and chat work.
- OpenAI and Gemini requests work with user-supplied credentials.
- Responses stream and can be cancelled.
- Provider can be switched without restarting the app.
- Credentials are protected at rest.
- Conversations persist across process restarts.
- Invalid credentials and network failures are handled.
- CI builds, tests, and runs lint.
- At least one physical Android device is tested.

## Milestone 2: Android interaction foundation

- App discovery and launch.
- ExecutionBackend API.
- Supported intent-based actions.
- Permission onboarding.
- User-consented screen observation evaluation.
- Accessibility integration feasibility and policy review.
- Action logging and state reporting.

## Milestone 3: Agent orchestration

- Planner and typed action schema.
- Tool registry.
- Risk classification and approvals.
- Execution state machine.
- Verifier and postcondition checks.
- Bounded retries, safe recovery, pause, and cancellation.

## Milestone 4: Voice and background operation

- Voice input/output.
- User-visible foreground execution.
- WorkManager for deferrable tasks.
- Persistent queue and notifications.
- Background limitations surfaced in UI.
- Virtual-display prototype only after device/API feasibility work.

## Milestone 5: Local AI and integrations

- Ollama-compatible local-network provider.
- On-device model runtime evaluation and adapter.
- Model routing and capability metadata.
- MCP client with trust controls and per-tool policy.
- File and browser integrations.
- Custom tool interface.

## Milestone 6: Release readiness

- Security and privacy review.
- Physical-device compatibility matrix.
- Performance, memory, and battery profiling.
- Reproducible release builds.
- GitHub APK release workflow.
- F-Droid metadata and inclusion preparation.
- User-facing documentation and known-limitations list.

## Issue ranges

- OD-001 to OD-099: foundation and assistant.
- OD-100 to OD-119: Android automation.
- OD-120 to OD-139: orchestration.
- OD-140 to OD-159: safety.
- OD-160 to OD-179: voice.
- OD-180 to OD-199: background runtime.
- OD-200 to OD-219: local AI.
- OD-220 to OD-239: MCP and integrations.
- OD-240 to OD-259: virtual display research.
- OD-260 to OD-279: release.
