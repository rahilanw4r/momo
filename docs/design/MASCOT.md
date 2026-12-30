# OpenDive Mascot: Fathom

Status: **Proposed**. Final artwork does not exist. The sheet below is a geometric concept sketch for direction only.

![Concept sketches of Fathom in seven states](assets/fathom-states-concept.svg)

Related: [Brand Identity](BRAND_IDENTITY.md) · [Design System](DESIGN_SYSTEM.md) · [Screens](SCREEN_SPECIFICATION.md)

## Concept

Fathom is a small **chambered nautilus**. A fathom is a unit of depth, and "to fathom" means to understand.

| Nautilus trait | Meaning in OpenDive |
|---|---|
| Shell built from separate chambers | A modular system, and tasks broken into steps |
| Controls its own buoyancy to move up and down | The user controls how deep the agent goes, and can always surface |
| A hood that closes over the opening | The approval gate and privacy: nothing passes until you say so |
| Navigates steadily rather than darting | Careful, verified execution |

## Name

**Recommended: Fathom.** Alternatives: **Sounding** (measuring depth before moving), **Ballast** (stability), **Pip** (short and friendly). "Fathom" is used by other software products, so treat it as a character name, not a product or trademark, until a search is done.

## Shape and silhouette

- A near-circular coiled shell, about 70% of the total area.
- An opening facing **right**, holding a small face with **one large round eye**.
- A rounded **hood** above the eye. It is the main expressive element.
- **Three** short, blunt tentacles. No hands, no mouth, no eyebrows.
- Two curved chamber stripes on the shell. Drop them below 32 dp.

The silhouette must read as "spiral plus eye" when filled with one colour.

## Colour

| Part | Colour |
|---|---|
| Shell | Shell white `#F3EADB` |
| Stripes and hood | Copper `#B5562B` |
| Face and tentacles | Lagoon `#4FA3AC` |
| Eye and line work | Ink `#0E1A1F` |

Illustrations keep these colours in both themes. On light backgrounds, give the shell a 2 dp Ink outline so it does not disappear.

## Personality

Calm, observant, and honest. Fathom is curious but never cute at the user's expense, never pleads, and never celebrates something unverified.

## States

| # | State | Drawing requirement | Used for |
|---|---|---|---|
| 1 | Default | Level, eye open, hood raised, tentacles relaxed | Onboarding, About, Assistant empty state |
| 2 | Thinking | Eye looks up, two small bubbles rise | Planning, waiting for a model response on first run |
| 3 | Working | Tilted forward, tentacles trailing, bubbles behind | Active-task illustration on Task details |
| 4 | Completed | Eye closed in an upward arc, level | Verified completion only |
| 5 | Something went wrong | Tilted back, eye flattened to a short line, hood slightly lowered | Full-screen errors |
| 6 | Waiting for permission | Hood lowered over the top of the eye, still, looking at the user | Permission setup |
| 7 | Empty task list | Resting low, eye half closed, one bubble | Empty Tasks and Automations |

State is always given in text as well. The illustration never carries meaning on its own.

## Where Fathom appears

Appears: app icon, splash mark, onboarding, permission setup, empty states, full-screen errors, About.

Does not appear: next to every message, in the bottom navigation, inside dense lists, in notifications' small icons beyond a single-colour mark, or **on the approval screen for high and critical actions**. Those screens must contain only the facts needed to decide.

At most one Fathom is visible at a time.

## Illustration requirements

- Original work, made for OpenDive. No traced or generated likeness of an existing character.
- License the artwork compatibly with F-Droid, and record it in the repository (Apache 2.0 or CC BY 4.0; maintainer decision).
- Master: SVG on a 240 × 240 grid with 16 units of clear space. Android: VectorDrawable, no embedded raster, no gradients or blur.
- Each state also needs a single-colour version.
- Animation, if added later, is limited to a blink, a hood movement, and bubbles. Respect the system "remove animations" setting with a static frame.
- Content descriptions: decorative images are hidden from screen readers when adjacent text already states the condition.
