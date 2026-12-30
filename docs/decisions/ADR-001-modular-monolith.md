# ADR-001: Modular Monolith

- Status: Accepted
- Date: 2026-12-30

## Context

OpenDive needs clear boundaries across UI, agent logic, provider adapters, Android automation, persistence, and runtime. Distributed services would add unnecessary operational complexity to an Android application.

## Decision

Build one Android application using independently testable Gradle modules. Introduce modules incrementally as contracts become stable.

## Consequences

Positive:
- Clear ownership and dependency boundaries.
- One installable application.
- Easier refactoring and integration testing.

Trade-offs:
- Gradle module configuration requires discipline.
- Avoid premature module proliferation.
