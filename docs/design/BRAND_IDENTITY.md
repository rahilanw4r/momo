# OpenDive Brand Identity

Status: **Proposed**. Nothing here is implemented yet; maintainer approval is pending.

Related: [Mascot](MASCOT.md) · [Design System](DESIGN_SYSTEM.md) · [Navigation](NAVIGATION.md) · [Screens](SCREEN_SPECIFICATION.md)

## Idea

A dive is a deliberate trip into somewhere you cannot see all of at once. You plan it, check your equipment, watch your depth, and you can always come back up. OpenDive treats agent work the same way: a plan before action, visible progress, and a reliable way to stop.

**Tagline:** Your phone. Your AI. Your control.

## Attributes and how they show up

| Attribute | In the product |
|---|---|
| Intelligence | Structured plans and clear reasoning summaries, not decorative "AI" effects |
| Freedom | Choice of cloud, local-network, or on-device model, presented as equals |
| Exploration | Depth and navigation cues in the mascot and empty states |
| Reliability | States are explicit; success is claimed only after verification |
| Control | Stop, pause, and approve are always easy to find |
| Privacy | Every task shows where it is processed |
| Open source | Plain language, documented behaviour, freely licensed assets |

## Visual principles

1. Flat, solid surfaces. Hierarchy comes from type, spacing, and tonal layers.
2. One brand colour (Tide) for actions. One attention colour (Buoy) reserved for "OpenDive needs you".
3. No decorative gradients, neon glows, glassmorphism, sparkle icons, or circuit-brain imagery.
4. Motion explains a change of state. It never suggests work that is not happening.

## Colour

| Name | Role | Light | Dark |
|---|---|---|---|
| Tide | Primary: actions, selection | `#0B5D66` | `#83D2DA` |
| Slate | Secondary: supporting controls | `#48636C` | `#AFCBD4` |
| Buoy | Attention: approvals, permissions | `#8A4A00` | `#FFB86B` |
| Kelp | Verified success | `#2E6B3F` | `#94D5A1` |
| Flare | Error, destructive | `#B3261E` | `#F2B8B5` |
| Background | Screen | `#F5F7F7` | `#0F1416` |
| Raised surface | Cards, sheets | `#FFFFFF` | `#1B2123` |

Full Material 3 role mapping, typography, spacing, shape, motion, and component rules are in the [Design System](DESIGN_SYSTEM.md). That file is the source of truth for values used in code.

## Typography and icons

- **IBM Plex Sans** for interface and reading text; **IBM Plex Mono** for tool names, arguments, endpoints, and logs. Both use the SIL Open Font License and are bundled in the app, so no Google Play services font provider is needed.
- **Material Symbols Rounded** (Apache 2.0), imported as individual vector drawables. Outlined when unselected, filled when selected.

## App icon

- Subject: Fathom's spiral shell and eye (see [Mascot](MASCOT.md)), without tentacles.
- Adaptive icon on a 108 × 108 dp canvas, with everything important inside the central 66 dp safe zone.
- Foreground: Shell white and Copper. Background: solid Tide `#0B5D66`.
- Monochrome layer for themed icons: shell outline, one chamber line, and the eye.
- Test at 24, 36, and 48 dp. If the chamber lines blur, remove them before shrinking them.
- No text, no gradient, no sparkle.

## Splash screen

- Use the AndroidX SplashScreen API (`androidx.core:core-splashscreen`) for consistent behaviour across versions.
- Solid Background colour for the current theme, with the icon mark centred. No wordmark, animation loop, or artificial delay.
- Dismiss as soon as the first screen can draw.

## Voice and writing

OpenDive sounds like a capable, calm co-pilot.

- Say what happened, then what the user can do.
- Name the app, tool, recipient, and destination precisely.
- Use "OpenDive" or a plain verb. The mascot does not speak in system messages.
- Never claim success before verification. Say "Sent, not yet confirmed" when that is the truth.
- No hype, fake enthusiasm, or anthropomorphic guilt. No exclamation marks in errors.

| Instead of | Write |
|---|---|
| "Oops! Something went wrong." | "Couldn't open Calendar. The app isn't installed." |
| "Magic is happening…" | "Planning" |
| "Done! All good!" | "Alarm set for 07:00. Verified in Clock." |
| "Allow access to continue" | "To read this screen, OpenDive needs screen access. You can turn it off at any time." |

## Distinctiveness

Do not imitate the icon, palette, layout, or motion of Skydive, Freedive, ChatGPT, Gemini, or other assistants. Before the first public release, do a name and mark search for "OpenDive" and "Fathom" (see the open questions in the [README](../../README.md#open-questions-for-maintainers)).
