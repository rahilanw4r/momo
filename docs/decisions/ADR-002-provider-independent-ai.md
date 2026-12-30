# ADR-002: Provider-Independent AI Architecture

- Status: Accepted
- Date: 2026-12-30

## Context

OpenDive must support cloud, on-device, and local-network models without coupling orchestration to one vendor SDK.

## Decision

Define a common AI provider contract for streaming, capability metadata, structured outputs, tool-call mapping, cancellation, and normalized errors. Preserve provider-specific capabilities explicitly rather than pretending every provider behaves identically.

## Consequences

Providers can be switched or added with limited impact on agent logic. Adapter contract tests are required. Feature parity must not be assumed.
