# ADR-007: Persistent Task State and Side-Effect Recovery

- Status: Accepted
- Date: 2026-12-30

## Context

Android processes may be stopped. Retrying an action after a crash can duplicate a message, submission, or other external side effect.

## Decision

Persist task and action state independently from the execution process. Use WorkManager for deferrable work and foreground services for active user-visible work. Mark non-idempotent actions as uncertain after interruption and reconcile before retrying.

## Consequences

Recovery logic is more involved but avoids blindly repeating externally visible actions. No promise of unrestricted background control is made.
