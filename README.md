<h1 align="center"><img src=".github/assets/header.svg" width="100%" alt="Momo: A personal AI agent for Android" /></h1>

<p align="center"><strong>Your little AI companion.</strong><br>An open-source personal AI agent for Android.</p>

<p align="center"><a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-136B64" alt="License: MIT"></a></p>

> [!IMPORTANT]
> **Momo is in early development and not ready for daily use.** The Android project builds toward Milestone 1. See [Feature status](#feature-status) for what is in progress and what is only planned.

[What it is](#what-momo-is) · [Meet Momo](#meet-momo) · [Capabilities](#feature-status) · [Architecture](#architecture) · [Privacy](#privacy-and-security) · [Build](#installation-and-build) · [Contribute](#contributing)

## Start here

**Use it**

Momo has no release yet, so build it from source.

**Get the code**

```bash
git clone https://github.com/rahilanw4r/Momo.git
cd Momo
./gradlew assembleDebug   # on Windows: gradlew.bat assembleDebug
```

## What Momo is

A tiny steamed dumpling that lives on your phone. You tell it what you need, by text or voice. It answers, or makes a plan, asks before anything sensitive, does the steps Android allows, checks the result, and tells you what happened.

**The problem:** AI chats can explain how to do something on your phone, but you still tap through the apps yourself. Existing automation is often fragile, opaque, or tied to one AI vendor. Momo aims to do the work with the model you choose, where you can see and stop it.

## Meet Momo

| Cozy Momo | Active Momo |
|:---:|:---:|
| <img src="brand/mascot/momo-cozy-light.svg" alt="Cozy Momo, a smiling cream dumpling" width="200"> | <img src="brand/mascot/momo-active-light.svg" alt="Active Momo with headphones and a teal digital face" width="200"> |
| Chatting, listening, waiting for you | Working on a task |

Same character, two forms. When a task starts, Momo glows, steams, and puts on its headphones. When it finishes, the dumpling is back.

<img src="brand/transformation/momo-transformation-light.svg" alt="Five-frame transformation from Cozy to Active Momo">

See all [twelve expressions](docs/design/MASCOT.md#expressions).

## How it will work

```mermaid
flowchart LR
    A["You ask"] --> B["Momo plans"]
    B --> C{"Sensitive?"}
    C -- yes --> D["You approve or reject"]
    C -- no --> E["Act: one step"]
    D -- approve --> E
    D -- reject --> H["Report"]
    E --> F["Check result"]
    F -- more steps --> C
    F -- done or blocked --> H
```

Tasks move through `CREATED`, `QUEUED`, `PLANNING`, `WAITING_FOR_APPROVAL`, `EXECUTING`, `VERIFYING`, `PAUSED`, `COMPLETED`, `FAILED`, and `CANCELLED`.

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
| Artwork | [Brand assets](brand/README.md) |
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
| Streaming text chat with saved conversations, Markdown & syntax highlighting | **In progress** (implemented & unit-tested; device re-test pending) | 1 |
| OpenAI, Gemini, Anthropic, OpenRouter & Ollama adapters, encrypted keys | **In progress** (implemented & `MockWebServer`-tested; live API re-test pending) | 1 / 5 |
| `ProviderRouter` (blocks silent local→cloud fallback) | **In progress** (implemented & unit-tested) | 5 |
| Light & dark themes, animated Cozy/Active mascot, floating pill dock | **In progress** (implemented; visual re-test pending) | 1 |
| Permissions & limits overview screen | **In progress** (implemented) | 1 / 2 |
| App launch and supported Android intents | Planned | 2 |
| Screen observation evaluation & accessibility review | Planned, pending feasibility and policy review | 2 |
| Multi-step planning, approvals, verification | Planned | 3 |
| Task history, pause, resume, cancel, audit trail | Planned | 3 |
| Voice input and output | Planned | 4 |
| Background execution, task queue, scheduled work | Planned | 4 |
| Virtual-display execution | Experimental, not started | 4, gated research |
| On-device models, MCP client, browser and file tools | Planned | 5 |
| Saved routines and automations | Planned | Unscheduled |

See [Implementation Status](docs/implementation/IMPLEMENTATION_STATUS.md) and [Third-Party Notices](THIRD_PARTY_NOTICES.md).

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

Momo **cannot** offer unrestricted or hidden control of your phone:

| Area | Limitation |
|---|---|
| AccessibilityService | Must be enabled by you. Android can block it for sideloaded apps until restricted settings are allowed, and Android 17's [Advanced Protection](https://thehackernews.com/2026/10/android-17-advanced-protection-locks.html) revokes it for apps that are not accessibility tools. Momo will not claim to be one. |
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

## Interface

A warm, restrained design: cream surfaces, charcoal type, muted teal for actions, IBM Plex, light and dark themes.

| Assistant | Tasks | Automations | Settings |
|---|---|---|---|
| Talk to Momo, pick a model, watch the active task | Running, queued, past work | Routines and triggers | Providers, models, privacy, permissions |

Models are managed in Settings, with a quick selector on Assistant. No screenshots yet: they will come from real builds.

## Installation and build

Build and test from source:

```bash
git clone https://github.com/rahilanw4r/Momo.git
cd Momo
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. See [Development Setup](docs/development/SETUP.md).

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

**Read in this order:** [PRD](docs/product/PRD.md) → [Architecture](docs/engineering/ARCHITECTURE.md) → [ADRs](docs/decisions/) → [Task backlog](docs/engineering/DEVELOPMENT_TASKS.md) → the design documents for the screen you are building, including [Mascot](docs/design/MASCOT.md).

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
11. Use the artwork in [`brand/`](brand/README.md). Call the product **Momo**, with no suffix.

**Milestone 1 is accepted when** the app installs and launches on the declared Android range; navigation and chat work; OpenAI and Gemini work with your own keys; responses stream and cancel; providers switch without restart; keys are protected at rest; conversations survive process restarts; invalid keys and network failures are handled; CI builds, tests, and lints; and at least one physical device has been tested.

**Milestone 1 does not include** automation, agent planning, voice, or background execution. Do not simulate them.

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md). Open an [issue](https://github.com/rahilanw4r/Momo/issues) before a substantial feature or architecture change. Design and documentation help is welcome now.

## Reporting a security issue

Do not open a public issue for an exploitable vulnerability. Follow [SECURITY.md](SECURITY.md) to contact the maintainer privately.

## Open questions for maintainers

1. Is the v1 Momo artwork approved, and under which licence?
2. Has "Momo" been cleared? It is a widely used name with existing software trademark registrations.
3. What application ID and minimum and target SDK? Proposed ID: `io.github.rahilanw4r.momo` (not yet set).
4. Which milestone do Automations belong to? It has no task IDs or requirements yet.
5. Should the proposed [approval protections](docs/design/SCREEN_SPECIFICATION.md#13-approval-and-confirmation-m3) become an ADR?
6. Should `PAUSED` carry a reason (user, needs input, handoff, uncertain action)?
7. How will local-network HTTP be handled? Android blocks cleartext by default and cannot allow just private address ranges.
8. Will the project register for Android developer verification?

## License

[MIT License](LICENSE).

<p align="center"><img src=".github/assets/footer.svg" width="100%" alt="Made by Rahil Anwar" /></p>
