# ADR-006: On-Device and Local-Network AI

- Status: Accepted
- Date: 2026-12-30

## Context

Users need both local inference on the phone and inference through a model server on their private network.

## Decision

Support separate on-device and local-network provider adapters. Add explicit model routing and a visible processing destination. A local-only or sensitive task must never silently fall back to a cloud model.

## Consequences

The app must check runtime/device capabilities and local endpoint reachability. Model memory, latency, battery, and privacy trade-offs must be communicated.
