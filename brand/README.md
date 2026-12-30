# Momo brand assets

Original vector artwork for Momo. Status: **v1, awaiting maintainer approval**. Not yet tested on a device or launcher.

| Folder | Contents |
|---|---|
| `logo/` | Lockup and wordmark (light and dark), simplified icon, one-colour icon, launcher mask preview |
| `mascot/` | Cozy and Active Momo, light and dark |
| `expressions/` | Twelve states, plus light and dark sheets |
| `transformation/` | Five-frame Cozy to Active concept, light and dark |
| `android/res/` | VectorDrawables (both forms, all states, night variants) and the adaptive launcher icon |

`light` and `dark` in a filename mean **the background it is designed for**.

## Editing

All artwork is generated from one character definition, so the two forms cannot drift apart. Do not hand-edit the SVG or XML output.

```bash
python3 brand/tools/generate.py
```

## Android use

Copy `android/res/` into the app module or `core/designsystem` when it exists (launcher resources belong in `app`). Target `minSdk` 24 or higher for these vectors; launcher devices below API 26 also need raster fallbacks, which are not included.

## Licence and credits

Artwork licence: **to be decided by the maintainer** (see the [README](../README.md#open-questions-for-maintainers)). The wordmark is outlined from IBM Plex Sans, which is under the SIL Open Font License 1.1.

See [Mascot](../docs/design/MASCOT.md) for usage rules.
