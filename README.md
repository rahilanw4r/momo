# OpenDive

**Your phone. Your AI. Your control.**

[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-0B5D66)](LICENSE)

OpenDive is an open-source Android AI agent. The goal is an app that takes an instruction, plans it, carries it out on your phone through mechanisms you have approved, checks the result, and tells you what happened.

> [!IMPORTANT]
> **Project status: specification stage.** There is no Android app, APK, or Gradle project yet. Everything below describes what will be built. The next step is [Milestone 1](#roadmap).

[Status](#feature-status) · [Architecture](#architecture) · [Privacy and security](#privacy-and-security) · [Design](#brand-and-interface) · [Build](#installation-and-build) · [Implementation guide](#implementation-guide-for-ai-agents-and-contributors) · [Contributing](#contributing)

## Vision and mission

**Vision:** your phone does the tedious parts for you, using the AI you choose, without you giving up control of it.

**Mission:** build an auditable Android agent in the open, where the model proposes and the application decides what is allowed.

An agent is more than a chatbot. When OpenDive has an authorised way to do something, it should do it rather than explain how. When it does not, it should say so and hand the step to you.

## Documentation

| Topic | Document |
|---|---|
| Requirements and risk model | [Product Requirements](docs/product/PRD.md) |
| Modules, interfaces, agent loop | [Technical Architecture](docs/engineering/ARCHITECTURE.md) |
| Milestones | [Roadmap](docs/product/ROADMAP.md) |
| Task IDs and completion criteria | [Development Tasks](docs/engineering/DEVELOPMENT_TASKS.md) |
| Decisions | [Architecture Decision Records](docs/decisions/) |
| Local environment | [Development Setup](docs/development/SETUP.md) |
| Identity and writing style | [Brand Identity](docs/design/BRAND_IDENTITY.md) |
| Mascot | [Mascot](docs/design/MASCOT.md) |
| Navigation | [Navigation](docs/design/NAVIGATION.md) |
| Compose tokens and components | [Design System](docs/design/DESIGN_SYSTEM.md) |
| Screen by screen | [Screen Specification](docs/design/SCREEN_SPECIFICATION.md) |

## Feature status

| Status | Meaning |
|---|---|
| **Implemented** | Merged, tested, and exercised on a device or documented test environment |
| **In progress** | Being built; not ready to rely on |
| **Planned** | Specified; no working code |
| **Experimental** | Depends on unproven feasibility; may be dropped |

| Feature | Status | Milestone |
|---|---|---|
| Streaming chat with saved conversations | Planned | 1 |
| OpenAI and Gemini providers, encrypted keys | Planned | 1 |
| App launch and supported Android intents | Planned | 2 |
| Permission setup and screen observation evaluation | Planned | 2 |
| Accessibility-based interaction (tap, scroll, swipe, type) | Planned, pending feasibility and policy review | 2 |
| Planning, approvals, verification, recovery | Planned | 3 |
| Voice input and output | Planned | 4 |
| Background execution, task queue, scheduled work | Planned | 4 |
| Virtual-display execution | Experimental, not started | 4, gated research |
| Ollama and local-network endpoints, on-device models | Planned | 5 |
| MCP client, browser and file tools, extensions | Planned | 5 |
| Saved routines and automations | Planned | Unscheduled |
| Anthropic and OpenRouter adapters | Planned (design only in requirements) | Unscheduled |
| Context-aware assistance and suggestions | Planned | Unscheduled |

**Implemented today: nothing in the app.** The repository contains specifications and policies.

## How it will work

```text
instruction → understand → plan → validate → approve (if needed)
            → execute one action → observe → verify → continue, recover, or report
```

Tasks move through `CREATED`, `QUEUED`, `PLANNING`, `WAITING_FOR_APPROVAL`, `EXECUTING`, `VERIFYING`, `PAUSED`, `COMPLETED`, `FAILED`, and `CANCELLED`. Each has a [distinct appearance](docs/design/DESIGN_SYSTEM.md#task-states).

## Architecture

A modular monolith with Clean Architecture boundaries and MVVM presentation.

```mermaid
flowchart TD
    UI["feature/* (Compose UI, ViewModels)"] --> ORCH["agent/* (orchestrator, planner, verifier)"]
    ORCH --> SAFETY["agent/safety (policy, approvals)"]
    ORCH --> AIAPI["ai/api"]
    ORCH --> EXEC["automation/api"]
    AIAPI --- PROVIDERS["openai · gemini · anthropic · openrouter · ollama · ondevice"]
    EXEC --- BACKENDS["intents · accessibility · observation · gestures · virtualdisplay"]
    ORCH --> STORE["core/database, datastore, security"]
    RUNTIME["runtime/* (foreground, workers, queue)"] --> ORCH
```

- Domain modules do not depend on Android UI or provider SDKs.
- AccessibilityService is one execution backend, not the automation architecture.
- Safety policy runs in application code before every action.
- Modules are added when their contract and tests are ready, not as empty shells.

Details: [Architecture](docs/engineering/ARCHITECTURE.md).

## Technology stack

Kotlin · Jetpack Compose · Coroutines and Flow · Hilt · Room · DataStore · OkHttp · Kotlin Serialization · WorkManager · Foreground Services · Android Keystore-backed encryption · JUnit and Compose UI tests

SDK levels and library versions will be pinned in the Gradle version catalog during OD-001 and OD-002.

## AI strategy

| Where it runs | Options | Notes |
|---|---|---|
| Cloud | OpenAI, Gemini, Anthropic, OpenRouter, other compatible providers | Your own API keys; provider terms and costs apply |
| Local network | Ollama-compatible and OpenAI-compatible endpoints | Destination is judged by the actual host |
| On device | On-device inference | Depends on hardware, memory, and runtime validation |

- One provider contract covers streaming, capabilities, tool calls, cancellation, and errors. Providers are not assumed to behave alike.
- You can add providers, set credentials, choose models, test connections, and see availability and capabilities.
- Every task shows where it is processed.
- A local-only or sensitive task is **never** silently sent to a cloud provider.

## Android automation and its limits

Planned capabilities: launching apps, observing the screen with consent, and tapping, scrolling, swiping, and typing where a backend supports it.

OpenDive **cannot** offer unrestricted or hidden control of your phone:

| Area | Limitation |
|---|---|
| AccessibilityService | Must be enabled by you. Android can block it for sideloaded apps until restricted settings are allowed, and Android 17's [Advanced Protection](https://thehackernews.com/2026/10/android-17-advanced-protection-locks.html) revokes it for apps that are not accessibility tools. OpenDive will not claim to be one. |
| Google Play | [Play policy](https://support.google.com/googleplay/android-developer/answer/10964491) prohibits non-accessibility-tool apps from using the Accessibility API to plan and act autonomously. Play is not a release target. |
| Screen capture | MediaProjection needs your consent, is visibly indicated, and cannot control touches. Protected windows appear blank. |
| Background execution | Limited by foreground service rules, Doze, and manufacturer battery management. Schedules can be delayed. |
| Virtual displays | Device-dependent research. Many apps may not work on them. |
| Local network | Apps targeting Android 17 need the [local network permission](https://developer.android.com/privacy-and-security/local-network-permission). |

## Privacy and security

- Model output, screen text, notifications, web pages, files, and messages are untrusted input. Prompt injection cannot grant permissions.
- Every action is checked for schema, tool availability, permission scope, risk, and approval.
- Provider keys are encrypted with Android Keystore-backed mechanisms and never logged.
- Non-idempotent actions are not blindly retried after interruption.
- Pause, cancel, and stop are always available. Stopping cannot undo what already happened.

| Risk | Examples | Policy |
|---|---|---|
| Low | Open an app, scroll, search | May run within granted scope |
| Medium | Fill a form, change a non-sensitive setting | Contextual confirmation or policy gate |
| High | Send, publish, delete | Explicit confirmation |
| Critical | Payments, financial or security changes | Never autonomous; authorisation at execution time |

These are design commitments. No security or privacy audit has happened. See [SECURITY.md](SECURITY.md) and [PRIVACY.md](PRIVACY.md).

## Brand and interface

OpenDive's look is calm and flat: a deep teal (**Tide**) for actions, amber (**Buoy**) only when the agent needs you, IBM Plex type, and no decorative gradients or glows.

**Fathom**, a chambered nautilus, is the proposed mascot. Its hood lowers when it is waiting for your permission.

![Concept sketches of Fathom in seven states](docs/design/assets/fathom-states-concept.svg)

*Concept sketch, not final artwork.*

### Navigation

| Assistant | Tasks | Automations | Settings |
|---|---|---|---|
| Conversation, model choice, active task | Running, queued, past work | Routines and triggers | Providers, models, privacy, permissions |

Models live in Settings, with a quick selector on the Assistant screen. See [Navigation](docs/design/NAVIGATION.md) for the reasoning.

## Screenshots

No screenshots exist because the app has not been built. These will be captured from real builds:

| Assistant | Task details | Approval | Settings |
|---|---|---|---|
| *Not yet available* | *Not yet available* | *Not yet available* | *Not yet available* |

## Installation and build

There is nothing to install or build yet. Once OD-001 and OD-002 are done, the expected commands are:

```bash
git clone https://github.com/rahilanw4r/opendive.git
cd opendive
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

The debug APK is expected at `app/build/outputs/apk/debug/app-debug.apk`. See [Development Setup](docs/development/SETUP.md).

**Distribution plan:** GitHub Releases and F-Droid submission preparation. F-Droid inclusion is not guaranteed. Google's [developer verification](https://developer.android.com/blog/posts/android-developer-verification-rolling-out-to-all-developers-on-play-console-and-android-developer-console) requirement is due to expand globally in 2027 and will affect how APKs install on certified devices, including ones from GitHub.

## Roadmap

| Milestone | Outcome |
|---|---|
| **1. Foundation** (OD-001 to OD-015) | Installable app with configurable, streaming AI chat |
| 2. Android interaction | App launch, execution backend API, permissions |
| 3. Agent orchestration | Planner, safety, approvals, verification, recovery |
| 4. Voice and background | Voice, foreground execution, scheduling |
| 5. Local AI and integrations | Ollama, on-device models, MCP, tools |
| 6. Release readiness | Reviews, device matrix, reproducible releases |

Full detail: [Roadmap](docs/product/ROADMAP.md).

## Implementation guide for AI agents and contributors

This section is the handoff for Antigravity and anyone else writing code.

**Read in this order:** [PRD](docs/product/PRD.md) → [Architecture](docs/engineering/ARCHITECTURE.md) → [ADRs](docs/decisions/) → [Task backlog](docs/engineering/DEVELOPMENT_TASKS.md) → the design documents for the screen you are building.

**If documents disagree:** ADRs win, then Architecture, then PRD, then Roadmap and backlog, then design documents. Report the conflict instead of picking silently.

**Rules**

1. Follow the repository architecture. Do not replace it.
2. **Implement Milestone 1 first**, one OD task at a time.
3. Never present placeholder or mock behaviour as completed.
4. Add a dependency only when needed; record why and check its licence for F-Droid compatibility. Avoid proprietary libraries, including Google Play services.
5. Keep module boundaries. Do not put everything in `app`.
6. Write tests with each change, especially for policy, state transitions, and error paths.
7. Record significant decisions as new ADRs.
8. Preserve the privacy and security requirements.
9. Run the build, tests, and lint, and **report the actual results**, including failures and anything not tested.
10. Update the feature status table only when the [definition of Implemented](#feature-status) is met.

**Milestone 1 is accepted when** the app installs and launches on the declared Android range; navigation and chat work; OpenAI and Gemini work with your own keys; responses stream and cancel; providers switch without restart; keys are protected at rest; conversations survive process restarts; invalid keys and network failures are handled; CI builds, tests, and lints; and at least one physical device has been tested.

**Milestone 1 does not include** automation, agent planning, voice, or background execution. Do not simulate them.

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md). Open an issue before a substantial feature or architecture change.

## Reporting a security issue

Do not open a public issue for an exploitable vulnerability. Follow [SECURITY.md](SECURITY.md) to contact the maintainer privately.

## Open questions for maintainers

1. Which milestone should Automations belong to? It has no task IDs or functional requirements yet.
2. What are the minimum and target SDK levels, and the application ID?
3. Is the proposed identity (palette, type, Fathom) approved? Under which licence should artwork be released?
4. Has "OpenDive" been checked for conflicts? OpenAI's recent Skydive is a similar name in the same field, and [OpenDroid](https://github.com/yashab-cyber/opendroid) has a similar name and tagline.
5. Should the proposed [approval protections](docs/design/SCREEN_SPECIFICATION.md#13-approval-and-confirmation-m3) become an ADR?
6. Should `PAUSED` carry a reason (user, needs input, handoff, uncertain action) in the domain model?
7. How will local-network HTTP be handled? Android blocks cleartext by default and its configuration cannot allow just private address ranges.
8. Will the project register for Android developer verification?

## License

[Apache License 2.0](LICENSE).
