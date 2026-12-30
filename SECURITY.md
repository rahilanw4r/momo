# Security Policy

## Reporting a vulnerability

Do not report exploitable vulnerabilities in public issues. Contact the repository maintainer privately through the GitHub profile contact options and include reproduction steps, impact, affected versions, and any suggested mitigation. Avoid including real credentials or personal data.

## Security requirements

- Treat model output as untrusted input.
- Validate tool names, arguments, schemas, permissions, and risk levels before execution.
- Keep approval and policy enforcement outside the model.
- Require explicit confirmation for high-impact actions.
- Require execution-time user authorization for critical actions.
- Encrypt provider secrets with Android Keystore-backed mechanisms.
- Never log secrets, authentication headers, or sensitive screen contents.
- Avoid arbitrary shell execution by default.
- Apply tool allowlists and trust controls to MCP integrations.
- Track external side effects to prevent duplicate execution after process death.
- Provide pause, cancellation, and emergency-stop controls.

## Scope

The project is in its specification and foundation stage. These requirements are design commitments, not evidence that the application has already been security-tested.
