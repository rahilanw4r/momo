# Momo Design System (Jetpack Compose)

Status: **Planned** for `core/designsystem` (OD-004). This file is the source of truth for visual values.

Related: [Mascot](MASCOT.md) · [Brand Identity](BRAND_IDENTITY.md) · [Navigation](NAVIGATION.md) · [Screens](SCREEN_SPECIFICATION.md)

## Theme structure

```kotlin
@Composable
fun MomoTheme(
    themeMode: ThemeMode = ThemeMode.System, // System, Light, Dark
    useDynamicColor: Boolean = false,        // opt-in, Android 12+
    content: @Composable () -> Unit
)
```

Build on Material 3. Add colours Material lacks (success, attention aliases) through a `CompositionLocal`, for example `MomoTheme.extended.success`. Feature modules use tokens only, never literal colours, sizes, or durations.

Dynamic colour is off by default to keep the identity. If enabled, success, attention, and error colours stay fixed so task states keep their meaning.

## Colour

Cream is the light surface family, charcoal carries type and Momo's display, teal is the accent.

| Role | Light | Dark |
|---|---|---|
| primary / onPrimary | `#136B64` / `#FFFFFF` | `#7FD8CF` / `#003733` |
| primaryContainer / on | `#CDEBE7` / `#06302C` | `#0D514B` / `#CDEBE7` |
| secondary / onSecondary | `#505C61` / `#FFFFFF` | `#B8C6CB` / `#233135` |
| secondaryContainer / on | `#DDE5E7` / `#171F22` | `#39474C` / `#DDE5E7` |
| tertiary (attention) / on | `#8A4A00` / `#FFFFFF` | `#FFB86B` / `#492900` |
| tertiaryContainer / on | `#FFDDB5` / `#2C1600` | `#693C00` / `#FFDDB5` |
| error / onError | `#B3261E` / `#FFFFFF` | `#F2B8B5` / `#601410` |
| errorContainer / on | `#F9DEDC` / `#410E0B` | `#8C1D18` / `#F9DEDC` |
| success / onSuccess (extended) | `#2E6B3F` / `#FFFFFF` | `#94D5A1` / `#00391A` |
| successContainer / on (extended) | `#CFEBD3` / `#0B2E16` | `#14522A` / `#CFEBD3` |
| background, surface | `#FBF7EF` | `#141617` |
| surfaceContainerLowest | `#FFFFFF` | `#0F1112` |
| surfaceContainerLow | `#F6F1E7` | `#191C1D` |
| surfaceContainer | `#F1EBDF` | `#1E2223` |
| surfaceContainerHigh | `#EAE3D6` | `#282D2F` |
| onSurface | `#22272B` | `#E8E6E1` |
| onSurfaceVariant | `#4A5156` | `#C3C7C9` |
| outline | `#6E767A` | `#8D9498` |
| outlineVariant | `#D5CEC0` | `#41484B` |

Cards use `surfaceContainerLowest` in light and `surfaceContainer` in dark.

Mascot-only colours, never used for UI state: cream `#F8ECD6`, shade `#EDD7B1`, coral `#F29A8A`, display teal `#5FD0C6`.

Text pairs must meet 4.5:1, and large text and meaningful icons 3:1. Add a unit test that computes contrast for every text pair.

## Typography

| M3 style | Font, weight | Size / line (sp) | Use |
|---|---|---|---|
| headlineMedium | Plex Sans SemiBold | 28 / 36 | Onboarding titles |
| titleLarge | Plex Sans SemiBold | 22 / 28 | Screen titles |
| titleMedium | Plex Sans Medium | 16 / 24 | Card and section titles |
| bodyLarge | Plex Sans Regular | 16 / 24 | Messages and reading text |
| bodyMedium | Plex Sans Regular | 14 / 20 | Supporting text |
| labelLarge | Plex Sans Medium | 14 / 20 | Buttons |
| labelMedium | Plex Sans Medium | 12 / 16 | Chips, navigation labels |
| `mono` (extended) | Plex Mono Regular | 13 / 20 | Arguments, endpoints, logs |

Use `sp`, support 200% font scale, and fall back to system fonts for unsupported scripts. Ship the OFL licence text with the fonts.

## Spacing, shape, elevation

- Spacing scale: `4, 8, 12, 16, 24, 32, 48` dp. Screen margin 16 dp (24 dp on medium width and above).
- Reading width: at most 640 dp.
- Touch targets: at least 48 × 48 dp.

| Shape | Radius | Use |
|---|---|---|
| extraSmall | 4 dp | Code blocks, inner message corner |
| small | 8 dp | Chips, text fields |
| medium | 12 dp | Cards, step rows |
| large | 16 dp | Message bubbles, composer |
| extraLarge | 24 dp | Bottom sheets, dialogs |
| full | 50% | Buttons, status pills |

Prefer tonal separation and 1 dp `outlineVariant` borders. Shadows only for sheets, dialogs, and menus.

## Motion

| Token | Duration | Use |
|---|---|---|
| short | 120 ms | Press, selection |
| medium | 240 ms | Expand and collapse, state change |
| long | 360 ms | Screen transitions |
| transform | 600 ms | Cozy to Active ([Mascot](MASCOT.md#transformation)); 360 ms back |

Use Material standard easing. Indeterminate indicators run only while an operation is really in flight. Honour the system animator scale.

## Components

| Component | Rules |
|---|---|
| `MomoButton` | Filled for the one primary action, outlined or tonal for alternatives, text for low emphasis. Destructive uses `error`. |
| `MomoStopButton` | Outlined `error`, stop icon plus "Stop". Same place in the strip, Task details, and composer. |
| `MomoTextField` | Outlined, persistent label, supporting and error text. Secret fields are masked with a reveal control. |
| `MomoCard` | Medium shape, 16 dp padding, no nested cards. Use only for a distinct object; lists use rows and dividers. |
| `StatusPill` | Icon, text, and colour. Never colour alone. |
| `DestinationChip` | "On device", "Local network · host", or "Cloud · provider". |
| `UserMessage` | End-aligned, `primaryContainer`, large shape. |
| `AssistantMessage` | Start-aligned, full width, no bubble. |
| `ExecutionCard` | Collapsible plan and steps, attached to the message that started the task. |
| `ToolActivityRow` | Tool or app icon, verb and target, state, duration; details expand in mono. |
| `ApprovalCard` | Buoy container; summary in the conversation with a **Review** button. |
| `RiskLabel` | "Low", "Medium", "High", "Critical" in words with an icon. |
| `Composer` | Text field, model-independent attach point, mic (only once voice ships), Send which becomes Stop while generating. |
| `MomoMascot` | Takes a state and derives the form as in [Mascot](MASCOT.md). Fixed sizes 32, 64, and 160 dp. |
| `EmptyState` | Illustration, one sentence, at most one action. |
| `ErrorState` | What failed, why if known, retry or fix action, expandable details with secrets redacted. |

## Task states

| `TaskStatus` | Label | Icon | Colour role | Actions |
|---|---|---|---|---|
| `CREATED` | New | `add_circle` | onSurfaceVariant | Cancel |
| `QUEUED` | Queued | `schedule` | secondary | Cancel |
| `PLANNING` | Planning | `route` | primary | Stop |
| `WAITING_FOR_APPROVAL` | Needs your approval | `front_hand` | tertiary | Review, Stop |
| `EXECUTING` | Working | `play_circle` | primary | Pause, Stop |
| `VERIFYING` | Checking result | `fact_check` | primary | Stop |
| `PAUSED` | Paused, with reason | `pause_circle` | secondary | Resume, Cancel |
| `COMPLETED` | Completed | `check_circle` | success | Run again |
| `FAILED` | Failed | `error` | error | Retry from safe step, Details |
| `CANCELLED` | Cancelled | `cancel` | outline | Run again |

Rules:

- "Thinking" in the chat means a model response is pending. It is not a task state.
- "Completed" requires verification. If a postcondition cannot be observed, show "Completed, not verified" on the affected step.
- Show "Step 2 of 5" only when a plan exists. Never show invented percentages.
- After process death, an action with an unknown outcome puts the task in `PAUSED` with "Check before continuing". It is never retried automatically if it is not idempotent ([ADR-007](../decisions/ADR-007-persistent-task-and-side-effect-state.md)).
- Stop cannot undo a side effect already made. Say what had already happened.

## Accessibility checklist

- Meaningful content descriptions and headings.
- Live-region announcements for state changes, not for every streamed token.
- Full TalkBack and Switch Access operation, logical focus order, keyboard support.
- Previews for light, dark, 200% font, right-to-left, and expanded width.
