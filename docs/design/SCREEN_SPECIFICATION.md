# Momo Screen Specification

Status: **Planned**. No screen is implemented. "M1" to "M6" refer to the [Roadmap](../product/ROADMAP.md); "unscheduled" means no milestone covers it yet.

Related: [Navigation](NAVIGATION.md) · [Design System](DESIGN_SYSTEM.md) · [Mascot](MASCOT.md)

## Shared rules

- One scaffold: top app bar, content, optional active task strip, optional navigation bar.
- Local data loads show a skeleton only after 300 ms. Network actions show progress on the control that started them.
- Errors follow `ErrorState`. Secrets, headers, and raw screen text never appear in error details.
- Momo's form and state follow the [mascot mapping](MASCOT.md#which-form-when), with at most one per screen.
- Back follows the [navigation rules](NAVIGATION.md#back-behaviour).

## 1. Splash (M1)

- **Purpose:** cover cold start.
- **UI:** centred Momo mark on the theme background.
- **Actions:** none.
- **Empty / Loading:** not applicable; it is itself the loading surface and adds no delay.
- **Error:** if local storage cannot open, show a recovery screen with details and an export-free "Reset local data" confirmation.
- **Navigation:** onboarding on first launch, otherwise Assistant. Removed from the back stack.

## 2. First-launch onboarding (M1)

- **Purpose:** introduce Momo, explain what it does today, and choose a model source.
- **UI:** three short pages: what it can do in this build; where your data goes; connect a model. Cozy Momo, happy. Greeting: "Hi, I'm Momo."
- **Actions:** Next, Skip, Add provider.
- **Empty:** no provider yet; "Set up later" is allowed.
- **Loading:** connection test on the provider page.
- **Error:** inline test failure; the user can still skip.
- **Navigation:** Back steps through pages; finishing replaces onboarding with Assistant.

## 3. Permission setup (M2)

- **Purpose:** request one capability at a time, when a feature needs it.
- **UI:** what it enables, what Momo can see, what it will not do, how to turn it off. Cozy Momo, curious.
- **Actions:** Continue to system settings, Not now.
- **Empty:** nothing needed.
- **Loading:** re-check status on return from system settings.
- **Error:** denied or blocked by Android (restricted settings, Advanced Protection): explain which, and what still works.
- **Navigation:** returns to the screen that asked. Never a wall at first launch.
- **Note:** accessibility access needs a separate prominent disclosure with an affirmative tap.

## 4. Assistant (M1 chat; agent features M3)

- **Purpose:** the central place to talk to and direct the agent.
- **UI:** top bar (small Momo, history, model selector with `DestinationChip`, new chat); message list; execution cards; suggestion chips; composer.
- **Actions:** send, stop generation, retry, copy, choose model, open a task, voice (M4).
- **Empty:** Cozy Momo, one sentence, and up to four suggestions that work **in this build** with the current permissions. No provider: "Add a model to start".
- **Loading:** Thinking Momo and the word "Thinking" until the first token, then streamed text. The list follows the stream unless the user has scrolled up.
- **Error:** inline on the failed turn: offline (Offline Momo), invalid key, rate limit, timeout, model not found, endpoint unreachable. Partial text is kept and marked "Stopped" or "Incomplete".
- **Navigation:** tab root.

Agent turns render in this order, showing only the parts that exist:

1. **Understood:** a one-line restatement, or a question if information is missing.
2. **Plan:** numbered steps with apps, tools, and risk.
3. **Approval:** `ApprovalCard` when required.
4. **Activity:** `ToolActivityRow` per action.
5. **Verification:** what was checked and what was observed.
6. **Outcome:** completed, failed, and skipped steps.

Changing model mid-conversation is marked in the transcript. Switching from local to cloud warns that the conversation history will be sent to that provider.

## 5. Conversation history (M1)

- **Purpose:** find and manage past conversations.
- **UI:** search, list grouped by date with title and model.
- **Actions:** open, rename, delete, clear all (confirmed).
- **Empty:** "No conversations yet", or "No matches".
- **Loading:** list skeleton.
- **Error:** database read failure with retry.
- **Navigation:** from Assistant; selecting returns to Assistant with that conversation.

## 6. Model selection (M1)

- **Purpose:** choose the model for this conversation.
- **UI:** bottom sheet grouped into On device, Local network, Cloud; capability tags (streaming, tools, images); availability.
- **Actions:** select, refresh, set default, Manage providers.
- **Empty:** "No providers configured" with Add.
- **Loading:** per-provider spinner; cached list stays usable.
- **Error:** provider row shows "Unavailable" and the reason. No automatic substitute is selected.
- **Navigation:** sheet over Assistant; dismiss keeps the current choice.

## 7. Provider configuration (M1: OpenAI, Gemini)

- **Purpose:** add, edit, and remove cloud or compatible providers.
- **UI:** provider list; form with type, name, base URL, API key (masked), model, data-destination note.
- **Actions:** test connection, save, delete (also deletes the key).
- **Empty:** provider types to add. Anthropic and OpenRouter appear only when their adapters exist.
- **Loading:** "Testing" on the button, cancellable.
- **Error:** field-level validation; distinct messages for authentication, network, TLS, and model errors.
- **Navigation:** Settings or Model selection → list → form; unsaved changes confirm.

## 8. Local model configuration (M5)

- **Purpose:** set up Ollama-compatible endpoints and on-device models.
- **UI:** two sections. Endpoint: URL, model, health status, cleartext warning. On device: compatibility, model size, storage, memory, battery notes, licence.
- **Actions:** test, list models, save; import or download with size confirmation; delete.
- **Empty:** short explanation of both options.
- **Loading:** health check; download progress in real bytes.
- **Error:** unreachable, local network permission missing, insufficient storage or memory, unsupported device.
- **Navigation:** from Settings.
- **Note:** label the destination from the **resolved host**, not the provider type. A compatible endpoint on a public address is cloud.

## 9. Task details (M3)

- **Purpose:** show exactly what one task did and is doing.
- **UI:** instruction, `StatusPill`, destination, plan steps, activity log, approvals, verification evidence.
- **Actions:** pause, resume, stop, retry from safe step, delete record.
- **Empty:** `CREATED` or `QUEUED` with no plan yet.
- **Loading:** streamed from Room.
- **Error:** failed step expanded with cause and whether it may have had an effect.
- **Navigation:** from Tasks, strip, chat, or notification.

## 10. Task history and Tasks root (M3)

- **Purpose:** manage all agent activity.
- **UI:** root lists Needs you, Running, Paused, Queued, then Recent. Full history has filters for Completed, Failed, Cancelled, search, and date groups.
- **Actions:** open, stop, resume, run again, clear history (confirmed).
- **Empty:** Cozy Momo, "Nothing on my list yet".
- **Loading:** list skeleton.
- **Error:** read failure with retry.
- **Navigation:** tab root → History → Task details.

## 11. Automation library (unscheduled)

- **Purpose:** saved routines and schedules.
- **UI:** list with name, trigger, next run, last result, enable switch.
- **Actions:** create, run now, enable or disable, edit, duplicate, delete, view run history.
- **Empty:** "Save a routine to run it again".
- **Loading:** list skeleton.
- **Error:** row explains missing permission, provider, or failed last run.
- **Navigation:** tab root; runs open Task details.

## 12. Automation editor (unscheduled)

- **Purpose:** define trigger and steps.
- **UI:** name, trigger (manual or time first), instruction or steps, model and destination, constraints, required permissions.
- **Actions:** test run, save, discard.
- **Empty:** new routine with manual trigger.
- **Loading:** permission and provider checks.
- **Error:** inline validation; cannot enable while requirements are unmet.
- **Navigation:** from library; unsaved changes confirm.
- **Rules:** schedules state that Android may delay them. A scheduled run never pre-approves a high or critical action; it waits and notifies.

## 13. Approval and confirmation (M3)

- **Purpose:** an informed, explicit decision about one action.
- **UI:** action in plain words; app, target or recipient, full content to be sent; risk label; destination; what happens if rejected. A small waiting Momo sits in the header only, away from details and buttons.
- **Actions:** Approve (verb-specific, "Send message"), Reject, Stop task. No preselected default, and no "always allow" for high or critical.
- **Empty:** request expired or already resolved.
- **Loading:** buttons stay disabled until all details have rendered.
- **Error:** target changed or screen no longer matches: the approval is void and must be requested again.
- **Navigation:** full screen; Back decides nothing.
- **Critical actions** (payments, financial transactions, security changes): Momo does not execute them autonomously. The default is to hand the final step to the user. Any execution-time authorization flow needs its own design and review.

Proposed protections, pending maintainer approval:

- Bind each approval to the exact action arguments, single use, with expiry.
- Execution backends refuse to act on Momo's own windows and on system permission dialogs, so the agent cannot approve itself.
- Ignore obscured touches and hide non-system overlay windows where supported.
- Mark approval controls as sensitive to accessibility services where the platform allows, without breaking TalkBack. Verify on devices.

## 14. Permissions dashboard (M2)

- **Purpose:** see and revoke what Momo can do.
- **UI:** each capability with status, what uses it, and last use.
- **Actions:** grant, open system settings.
- **Empty:** no optional capability granted.
- **Loading:** status refresh on resume.
- **Error:** unavailable on this device or blocked by Android, with reason.
- **Navigation:** from Settings or a settings badge.

## 15. Privacy settings (M1 basics; M5 privacy mode)

- **Purpose:** control data flow and retention.
- **UI:** local-only mode (M5), retention period, diagnostic logging, data destinations per provider.
- **Actions:** clear conversations, clear task history, delete all data and keys (confirmed).
- **Empty:** no stored data.
- **Loading:** progress during deletion.
- **Error:** report exactly what could not be deleted.
- **Navigation:** from Settings.

## 16. General settings and Settings root (M1)

- **Purpose:** app configuration.
- **UI:** root: AI providers, Local models, Privacy, Permissions, Security, Appearance, Notifications, About. General: theme, dynamic colour, language (follows system).
- **Actions:** change preferences.
- **Empty:** not applicable.
- **Loading:** DataStore read; no spinner expected.
- **Error:** failed write reverts the control and says so.
- **Navigation:** tab root. Sections not built yet are omitted rather than shown disabled.

## 17. About Momo (M1)

- **Purpose:** version, licence, and project links.
- **UI:** mark, version and build, Apache 2.0, third-party licences, source, security reporting, privacy.
- **Actions:** open links, copy version.
- **Empty:** not applicable.
- **Loading:** licence list.
- **Error:** no browser available: show the URL to copy.
- **Navigation:** from Settings.
