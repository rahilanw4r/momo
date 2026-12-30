# Momo Mascot

Status: **v1 vector artwork, awaiting approval**. Animation is specified but not built.

Related: [Brand Identity](BRAND_IDENTITY.md) · [Design System](DESIGN_SYSTEM.md) · [Assets](../../brand/README.md)

## Anatomy (shared by both forms)

| Feature | Rule |
|---|---|
| Body | Wide, soft dumpling with a flat-rounded base, on a 240 × 240 grid |
| Pleated top | Three small folds with four pleat lines. The main silhouette cue |
| Face | Two oval eyes and a small mouth, low on the body |
| Cheeks | Soft coral |
| Hands and feet | Four tiny nubs |
| Colours | Cream `#F8ECD6`, underside `#EDD7B1`, outline `#22272B` |

Body, pleats, proportions, and face position never change between forms or states.

## Two forms

| | Cozy Momo | Active Momo |
|---|---|---|
| Art | ![Cozy Momo](../../brand/mascot/momo-cozy-light.svg) | ![Active Momo](../../brand/mascot/momo-active-light.svg) |
| Adds | Nothing | Headphones, dark face display, teal eyes, a small light on the knot |
| Means | Momo is with you | Momo is doing something |

### Which form, when

| Situation | Form | State |
|---|---|---|
| Idle, chat | Cozy | Idle, Happy, Curious |
| Voice capture | Cozy | Listening |
| Waiting for a chat reply | Cozy | Thinking |
| Task `CREATED`, `QUEUED` | Cozy | Idle |
| Task `PLANNING`, `EXECUTING`, `VERIFYING` | **Active** | Working |
| Task `WAITING_FOR_APPROVAL` | Cozy | Waiting for approval |
| Task `PAUSED` | Cozy | Paused |
| Task `COMPLETED` | Cozy | Task completed |
| Task `FAILED` | Cozy | Error |
| Task `CANCELLED` | Cozy | Idle |
| No network or model unreachable | Cozy | Offline |

The form is derived from persisted task state, never from a timer. Active Momo must not appear when nothing is running. A purely on-device setup is not "offline" just because there is no internet.

## Expressions

![Twelve Momo states](../../brand/expressions/expression-sheet-light.svg)

| State | Appearance | Purpose and use |
|---|---|---|
| Idle | Round eyes, small smile | Default, empty Assistant |
| Listening | Larger eyes, "o" mouth, sound arcs | Only while the microphone is actually open |
| Thinking | Eyes up, three dots | A model reply is pending |
| Happy | Arched eyes, open smile | Greeting, finished onboarding |
| Curious | One eye larger, raised brow, question mark | Asking for missing information |
| Confused | Uneven eyes, wavy mouth | Instruction could not be understood |
| Waiting for approval | Raised brows, level mouth, amber mark | A decision is needed |
| Working | Active form, focused display eyes | A task is running |
| Paused | Closed level eyes, pause mark | Paused or uncertain task |
| Task completed | Contented arches, check mark | **Verified** completion only |
| Error | Worried brows, frown, one drop | A failure; always with the reason in text |
| Offline | Half-closed eyes, crossed signal | Cannot reach the selected model |

If an outcome was not verified, use Idle and say so; do not use Task completed.

## Transformation

![Transformation frames](../../brand/transformation/momo-transformation-light.svg)

| Step | Change | Time (ms) |
|---|---|---|
| 1 to 2 | Soft teal halo fades in | 0 to 120 |
| 3 | Three steam wisps rise and fade | 80 to 320 |
| 4 | Headphones settle in; display fades and scales from 90% | 200 to 440 |
| 5 | Teal eyes and light turn on; halo fades out | 440 to 600 |

- Return to Cozy in 360 ms, reversing without steam, then show the outcome state.
- Never delay an action or a Stop control to finish an animation.
- If a task changes state mid-transition, go straight to the latest state.
- Do not replay between `PLANNING`, `EXECUTING`, and `VERIFYING`.
- With system animations removed, swap frames instantly.
- Implement with layered Compose drawing or an AnimatedVectorDrawable. No video, GIF, or new animation library.

## Where Momo appears

- App icon, splash, onboarding, permission setup, About.
- Assistant header and empty state; active task strip (32 dp or larger).
- Empty Tasks and Automations; full-screen errors.
- On the approval screen, only a small waiting Momo in the header, away from the details and buttons. It never reacts to, or nudges, the decision.

Not beside every message, not in bottom navigation, and not inside logs. One Momo per screen.

## Accessibility

State is always written in text too. When that text is present the image is decorative; otherwise describe it, for example "Momo, working".
