# OpenDive Design System (Jetpack Compose)

Status: **Planned** for `core/designsystem` (OD-004). This file is the source of truth for visual values.

Related: [Brand Identity](BRAND_IDENTITY.md) · [Navigation](NAVIGATION.md) · [Screens](SCREEN_SPECIFICATION.md)

## Theme structure

```kotlin
@Composable
fun OpenDiveTheme(
    themeMode: ThemeMode = ThemeMode.System, // System, Light, Dark
    useDynamicColor: Boolean = false,        // opt-in, Android 12+
    content: @Composable () -> Unit
)
```

Build on Material 3. Add colours Material lacks (success, attention aliases) through a `CompositionLocal`, for example `OpenDiveTheme.extended.success`. Feature modules use tokens only, never literal colours, sizes, or durations.

Dynamic colour is off by default to keep the identity. If enabled, success, attention, and error colours stay fixed so task states keep their meaning.

## Colour roles

| Role | Light | Dark |
|---|---|---|
| primary / onPrimary | `#0B5D66` / `#FFFFFF` | `#83D2DA` / `#00363C` |
| primaryContainer / on | `#CDE8E9` / `#052F35` | `#004F58` / `#CDE8E9` |
| secondary / onSecondary | `#48636C` / `#FFFFFF` | `#AFCBD4` / `#1A343C` |
| secondaryContainer / on | `#D6E4E9` / `#15272D` | `#314A53` / `#D6E4E9` |
| tertiary (Buoy) / on | `#8A4A00` / `#FFFFFF` | `#FFB86B` / `#492900` |
| tertiaryContainer / on | `#FFDDB5` / `#2C1600` | `#693C00` / `#FFDDB5` |
| error / onError | `#B3261E` / `#FFFFFF` | `#F2B8B5` / `#601410` |
| errorContainer / on | `#F9DEDC` / `#410E0B` | `#8C1D18` / `#F9DEDC` |
| success / onSuccess (extended) | `#2E6B3F` / `#FFFFFF` | `#94D5A1` / `#00391A` |
| successContainer / on (extended) | `#CFEBD3` / `#0B2E16` | `#14522A` / `#CFEBD3` |
| background, surface | `#F5F7F7` | `#0F1416` |
| surfaceContainerLowest | `#FFFFFF` | `#090F11` |
| surfaceContainerLow | `#EEF2F2` | `#171D1F` |
| surfaceContainer | `#E8EDED` | `#1B2123` |
| surfaceContainerHigh | `#E1E8E8` | `#252B2D` |
| onSurface | `#151C1E` | `#DEE3E5` |
| onSurfaceVariant | `#41494C` | `#BFC8CA` |
| outline | `#6F797C` | `#899295` |
| outlineVariant | `#BFC8CA` | `#3F484B` |

Cards use `surfaceContainerLowest` in light and `surfaceContainer` in dark.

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

Use Material standard easing. Indeterminate indicators run only while an operation is really in flight. Honour the system animator scale.

## Components

| Component | Rules |
|---|---|
| `OdButton` | Filled for the one primary action, outlined or tonal for alternatives, text for low emphasis. Destructive uses `error`. |
| `OdStopButton` | Outlined `error`, stop icon plus "Stop". Same place in the strip, Task details, and composer. |
| `OdTextField` | Outlined, persistent label, supporting and error text. Secret fields are masked with a reveal control. |
| `OdCard` | Medium shape, 16 dp padding, no nested cards. |
| `StatusPill` | Icon, text, and colour. Never colour alone. |
| `DestinationChip` | "On device", "Local network · host", or "Cloud · provider". |
| `UserMessage` | End-aligned, `primaryContainer`, large shape. |
| `AssistantMessage` | Start-aligned, full width, no bubble. |
| `ExecutionCard` | Collapsible plan and steps, attached to the message that started the task. |
| `ToolActivityRow` | Tool or app icon, verb and target, state, duration; details expand in mono. |
| `ApprovalCard` | Buoy container; summary in the conversation with a **Review** button. |
| `RiskLabel` | "Low", "Medium", "High", "Critical" in words with an icon. |
| `Composer` | Text field, model-independent attach point, mic (only once voice ships), Send which becomes Stop while generating. |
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
