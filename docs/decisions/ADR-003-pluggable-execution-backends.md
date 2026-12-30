# ADR-003: Pluggable Android Execution Backends

- Status: Accepted
- Date: 2026-12-30

## Context

Android interaction may use intents, AccessibilityService, user-assisted flows, or experimental virtual-display mechanisms. Each has different permissions and platform constraints.

## Decision

The orchestrator depends on an ExecutionBackend interface and capability model, not AccessibilityService internals.

## Consequences

Backends can be tested and replaced independently. No backend is assumed to provide unrestricted control. Accessibility and virtual-display approaches require separate feasibility, consent, and policy reviews.
