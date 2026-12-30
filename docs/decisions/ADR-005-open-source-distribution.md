# ADR-005: Open-Source Distribution

- Status: Accepted
- Date: 2026-12-30

## Context

The project should be auditable and distributable without depending on a single app store.

## Decision

Use Apache License 2.0 for original project code, publish source and APK releases through GitHub, and prepare for F-Droid inclusion subject to its review and requirements. Keep builds reproducible and audit third-party dependency licenses.

## Consequences

Release automation and supply-chain documentation are required. F-Droid inclusion is not guaranteed. Any third-party code must retain its original license and notices.
