# Contributing to Momo

Thanks for considering a contribution.

## Before changing code

- Read the product requirements in `docs/product/PRD.md`.
- Read the architecture in `docs/engineering/ARCHITECTURE.md`.
- Review the Architecture Decision Records in `docs/decisions/`.
- For UI work, read the [design system](docs/design/DESIGN_SYSTEM.md), [navigation](docs/design/NAVIGATION.md), [screen specification](docs/design/SCREEN_SPECIFICATION.md), and [mascot rules](docs/design/MASCOT.md). Regenerate artwork with `python3 brand/tools/generate.py`; do not hand-edit it.
- For a substantial feature or architecture change, open an issue first.

## Development principles

1. Keep model providers behind a provider-independent contract.
2. Keep the agent orchestrator independent of Android automation implementation details.
3. Validate every model-proposed action in application code.
4. Treat all observed screen and external content as untrusted input.
5. Persist task state and side-effect status before attempting recovery.
6. Add tests for policy decisions, state transitions, and error paths.
7. Do not commit credentials, keystores, signing passwords, personal data, or production logs.

## Pull requests

- Explain the problem and the intended behavior.
- Keep changes focused.
- Include tests and update documentation.
- Describe Android versions and devices tested.
- Do not claim a feature works unless it has been exercised on a real device or a clearly documented test environment.

## Branches

Use focused branches for proposed changes unless the repository maintainer explicitly asks for direct changes on `main`. Never force-push or rewrite shared history without approval.
