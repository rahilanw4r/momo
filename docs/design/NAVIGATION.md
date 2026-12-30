# Momo Navigation Specification

Status: **Planned**. Implementation starts with OD-004 in the [task backlog](../engineering/DEVELOPMENT_TASKS.md).

Related: [Screens](SCREEN_SPECIFICATION.md) · [Design System](DESIGN_SYSTEM.md) · [Architecture](../engineering/ARCHITECTURE.md)

## Destinations

| Destination | Icon (Material Symbols) | Owns | Feature modules |
|---|---|---|---|
| Assistant | `chat_bubble` | Conversation, input, model choice, active task | `feature/assistant`, `feature/chat`, `feature/history` |
| Tasks | `checklist` | Agent activity and execution history | `feature/tasks`, `feature/history` |
| Automations | `repeat` | Routines, schedules, triggers | `feature/automations` |
| Settings | `settings` | Providers, models, privacy, permissions, app | `feature/settings`, `feature/models`, `feature/permissions` |

Four destinations, always labelled. Assistant is the start destination.

## Momo and navigation

Assistant is Momo's home: the start destination and the primary experience. The mascot is never used as a tab icon, and its form never changes the navigation.

## Should Models have its own tab?

**No. Models stays inside Settings**, with a model selector in the Assistant top bar.

- Choosing a model for the current conversation is frequent; the selector handles it in one tap.
- Adding providers, keys, and endpoints is rare setup work and belongs with configuration.
- A fifth tab would dilute the three activity areas and crowd small screens at large font sizes.
- `feature/models` remains its own module, so promoting it later only changes the navigation graph.

Revisit if on-device model download and storage management becomes a frequent activity.

## Appearance and states

- Material 3 `NavigationBar` on compact width; `NavigationRail` on medium and expanded widths.
- Selected: filled icon, `secondaryContainer` indicator, `onSurface` label at medium weight.
- Unselected: outlined icon, `onSurfaceVariant` label.
- The bar is shown on the four top-level screens only. It is hidden on detail screens, editors, onboarding, and approval.

## Availability during early milestones

The shell with all four destinations is built in OD-004. A destination whose feature is not built shows a plain "Not available in this build" state with a link to the roadmap. It never shows sample data or controls that do nothing.

## Active task strip

A single bar above the navigation bar, on all top-level screens, whenever a task is `PLANNING`, `WAITING_FOR_APPROVAL`, `EXECUTING`, `VERIFYING`, or `PAUSED`.

- Shows a 32 dp Momo (Active while working, Cozy while waiting or paused), state, task title, current step, and processing destination.
- Actions: **Stop** (always, while the task can still be cancelled) and tap to open Task details.
- While waiting for approval it uses the Buoy container and offers **Review**, never Approve.
- With several tasks, show the one needing the user first, then "+2 more".

## Badges

| Where | Badge | Meaning |
|---|---|---|
| Tasks | Number | Tasks waiting for the user, plus unseen failures |
| Tasks | Dot | A task is running and nothing needs the user |
| Automations | Number | Automations disabled by an error or missing permission |
| Settings | Dot | A permission needed by an enabled feature was revoked |

Completed tasks never add a badge. Badges have spoken descriptions, for example "Tasks, 1 needs approval".

## Route map

```text
splash
onboarding → permissionSetup
assistant ─┬─ conversationHistory
           └─ modelSelector (bottom sheet)
tasks ─┬─ taskDetails/{taskId}
       └─ taskHistory
automations ─── automationEditor/{automationId?}
settings ─┬─ providers ── providerConfig/{providerId?}
          ├─ localModels
          ├─ permissions
          ├─ privacy
          ├─ general
          └─ about
approval/{approvalId}   (reachable from any destination and from notifications)
```

Routes are type-safe (`@Serializable`) Navigation Compose destinations. Pass IDs only, never prompts, keys, or screen content.

## Back behaviour

1. Close the keyboard, sheet, dialog, or menu that is open.
2. Pop the current detail screen.
3. From Tasks, Automations, or Settings top level, return to Assistant.
4. From Assistant, leave the app.

- Support predictive back.
- Back on the approval screen **decides nothing**. The task stays `WAITING_FOR_APPROVAL`.
- Back in an editor with unsaved changes asks before discarding.
- Leaving a screen never cancels a task.

## State preservation

- Each tab keeps its own back stack (`saveState` and `restoreState`, `launchSingleTop`).
- Reselecting the current tab returns to its root; reselecting at the root scrolls to the top.
- Drafts, scroll position, and filters survive configuration change and process recreation through `SavedStateHandle` or `rememberSaveable`.
- Task state comes from Room, never from navigation state.

## Entry from outside

- Notification taps open `taskDetails` or `approval` with a back stack rooted at Tasks.
- A stale approval link shows "This request is no longer active" and the task's current state.
- Approval cannot be granted from a notification for high or critical actions.
