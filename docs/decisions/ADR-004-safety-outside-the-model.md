# ADR-004: Safety Enforcement Outside the Model

- Status: Accepted
- Date: 2026-12-30

## Context

Model output can be malformed, mistaken, or influenced by untrusted screen and web content. A model must not grant itself authority.

## Decision

The model proposes actions. Application code validates schema, tool availability, permission scope, risk, and approval before execution. Every action is verified where observable.

## Consequences

Safety logic is testable and independent of prompt wording. Actions may be blocked or require user confirmation even when the model requests them.
