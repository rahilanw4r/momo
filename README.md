# OpenDive

**Your phone. Your AI. Your control.**

OpenDive is an open-source Android AI agent designed to understand instructions, plan multi-step tasks, interact with supported Android interfaces, verify outcomes, and recover safely from errors.

The project is designed around model choice and user control: cloud providers, on-device models, and local-network model servers are all first-class options.

> OpenDive is an active project specification. Features described in the roadmap are planned unless explicitly marked as implemented. Android platform restrictions mean background execution and UI automation capabilities vary by Android version, device, app, permissions, and distribution channel.

## Project goals

- Natural-language and voice-driven task instructions.
- A reliable agent loop: observe, plan, validate, act, verify, and report.
- Pluggable Android execution backends rather than dependence on one automation mechanism.
- Cloud AI, on-device AI, and local-network inference.
- User-visible foreground execution and appropriately scheduled background work.
- Persistent task state, cancellation, recovery, and transparent action logs.
- Explicit approval for sensitive actions.
- An extensible integration layer, including MCP where appropriate.
- Open development, reproducible builds, and a documented security model.

## Planned capabilities

| Area | Direction |
|---|---|
| Assistant | Text, voice, streaming responses, conversation history |
| Android interaction | App launch, UI observation, supported gestures and text entry |
| Agent runtime | Planning, tool execution, verification, safe recovery |
| Background work | Persistent task state, foreground sessions, scheduled work |
| AI providers | Provider-independent interface and configurable routing |
| Local AI | On-device inference and Ollama-compatible/local HTTP endpoints |
| Integrations | MCP client, browser and file tools, extension interfaces |
| Safety | Risk classification, approval gates, audit trail, emergency stop |

See [Product Requirements](docs/product/PRD.md), [Technical Architecture](docs/engineering/ARCHITECTURE.md), and [Roadmap](docs/product/ROADMAP.md).

## Technology direction

- Kotlin and Jetpack Compose
- Coroutines and Flow
- Hilt dependency injection
- Room and DataStore
- OkHttp and Kotlin serialization
- WorkManager for deferrable work
- Foreground services for active, user-visible sessions
- Android Keystore-backed credential protection
- JUnit and Compose UI tests

The exact Android SDK levels and library versions will be selected and pinned during the foundation milestone after compatibility testing.

## Repository layout

```text
app/
build-logic/
core/
feature/
agent/
ai/
automation/
integrations/
runtime/
docs/
```

The detailed planned module boundaries are documented in [Architecture](docs/engineering/ARCHITECTURE.md).

## Getting started

The Android application foundation is not yet implemented. Once the Gradle project is added, the expected local build commands are:

```bash
./gradlew clean
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

See [Development Setup](docs/development/SETUP.md) for the intended local environment and contribution workflow.

## Security and platform constraints

OpenDive must never treat model output as authority. Every proposed action is validated by application-side policy before execution. Screen text, notifications, web pages, files, and messages are untrusted input and may contain prompt-injection attempts.

High-impact actions require explicit user approval. Payments, financial operations, account-security changes, and similarly critical actions must not be performed autonomously.

Android does not provide unrestricted hidden background control of arbitrary apps. Accessibility, screen capture, foreground services, virtual displays, and background scheduling each have separate platform constraints and user-consent requirements. OpenDive will disclose its use of these capabilities and will not misrepresent itself as an accessibility tool to bypass store policies.

Read [SECURITY.md](SECURITY.md) and [Privacy](PRIVACY.md).

## Distribution

Planned initial distribution:
- GitHub Releases
- F-Droid submission preparation, subject to its inclusion and build requirements

F-Droid inclusion is not guaranteed. Google Play distribution is not currently a release target; its policies for autonomous accessibility-based automation require a separate compliance review.

## Contributing

Contributions are welcome once the implementation begins. Read [CONTRIBUTING.md](CONTRIBUTING.md), follow the architecture decisions in `docs/decisions/`, and open an issue for substantial design changes before implementation.

## License

OpenDive's original source code is intended to use the Apache License 2.0. See [LICENSE](LICENSE).
