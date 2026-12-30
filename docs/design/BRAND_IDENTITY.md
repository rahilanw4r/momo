# Momo Brand Identity

Status: **Proposed v1**. The app is not implemented.

Related: [Mascot](MASCOT.md) · [Design System](DESIGN_SYSTEM.md) · [Navigation](NAVIGATION.md) · [Screens](SCREEN_SPECIFICATION.md) · [Assets](../../brand/README.md)

![Momo logo](../../brand/logo/momo-logo-light.svg)

## Core

| | |
|---|---|
| Name | **Momo**, with nothing added: never "Momo AI", "Momo Agent", or "Momo Assistant" |
| Category | Personal AI Agent for Android |
| Tagline | Your little AI companion. |
| Story | A tiny steamed dumpling that lives in your phone. Calm, it is a cosy dumpling. When work begins, it becomes a tiny robot. Same character, two forms. |

## Personality

| Trait | What it means in the product |
|---|---|
| Friendly, cute | A warm character and plain, kind wording |
| Intelligent, curious | Asks a precise question when something is missing |
| Helpful, personal | Does the task where authorised; remembers only what the user allows |
| Dependable | Reports exactly what happened, including what failed |
| Calm, trustworthy | No urgency tricks, guilt, or claims it cannot verify |

**Cute character, mature software.** The charm belongs to the mascot and a few words of copy. Layouts, controls, permissions, and logs stay clean and exact.

## Voice

Momo speaks in the first person in conversation and short status lines. Approvals, permissions, security notices, and errors state facts first.

| Situation | Write | Avoid |
|---|---|---|
| Greeting | "Hi, I'm Momo. What can I help with?" | "Heyyy bestie!!" |
| Missing detail | "Which Asha should I message?" | "Oopsie, I'm confused!" |
| Working | "Opening Clock" | "Momo magic in progress…" |
| Approval | "Send this message to Asha?" | "Momo really wants to send this!" |
| Done | "Alarm set for 07:00. I checked it in Clock." | "All done, yay!" |
| Unverified | "I tapped Send, but couldn't confirm it went." | "Sent!" |
| Error | "I couldn't open Calendar. It isn't installed." | "Momo is sad 😢" |

Momo never says it misses the user, asks them to stay, or expresses hurt. A companion here means helpful and familiar, not emotionally demanding.

## Logo

| Asset | Use |
|---|---|
| `momo-logo-*` | Mascot and wordmark: README, website, About |
| `momo-wordmark-*` | Where the mascot already appears nearby |
| `momo-icon.svg` | Small sizes: no limbs, two pleats |
| `momo-icon-mono.svg` | One colour: themed icon, notification, print |

- Clear space: at least the width of the top knot on all sides.
- Minimum: 24 dp for the icon, 96 dp wide for the lockup.
- Do not stretch, rotate, recolour, add gradients or shadows, or remove the pleats.

The wordmark is IBM Plex Sans SemiBold, outlined.

## Launcher icon and splash

- Adaptive icon: Cozy Momo (simplified) on solid Teal `#136B64`, with a monochrome layer. Active Momo is never the launcher icon.
- Splash: AndroidX SplashScreen API, theme background, the mark centred, no artificial delay.

## Visual principles

1. Warm, flat surfaces; hierarchy from type and spacing, with cards only where content is a distinct object.
2. Teal for action, amber only when Momo needs you, coral only on Momo's cheeks.
3. No neon gradients, heavy glow, glassmorphism, sparkles, or cartoon UI chrome.
4. Motion explains a real state change.

Values are in the [Design System](DESIGN_SYSTEM.md).

## Names and marks

"Momo" is widely used by other products and has existing software trademark registrations. No availability or clearance is claimed. Seek a proper search before distribution under this name.
