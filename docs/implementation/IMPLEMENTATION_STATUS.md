# Momo Implementation Status

Last updated: 2026-12-30
Branch: `main` (direct development per maintainer instruction)

Status vocabulary: `Not Started` · `In Progress` · `Blocked` · `Implemented` · `Tested` · `Verified`

## Verification layers

| Layer | Meaning | Current state |
|---|---|---|
| **Automated CI / local JVM verification** | Gradle compiles debug & release variants, runs JVM unit, router & `MockWebServer` contract/regression tests, runs Android Lint, and builds `app-debug.apk`. | **Passing locally** (`39/39` tests, lint clean, 18 MB debug APK). Pushed to GitHub `main`. |
| **Screenshot / emulator visual audit** | Rendering each screen in an emulator or screenshot test suite and visually inspecting spacing, insets, dark/light themes, and animations. | **Not yet performed** (no emulator or screenshot runner in this headless Linux VM). |
| **Manual physical-device testing** | Installing the APK on a real Android phone and testing live API calls, Keystore round-trips, animations, and keyboard behavior. | **Not yet re-performed** after CASCADE-delete fix & visual redesign. |

Do **not** treat automated CI passing as visual screenshot, physical-device, or live-API verification.

## Recent major changes

1. **Motion system & animated mascot**
   - Added `MomoMotion.kt` (central duration/spring/easing tokens, `NavHost` screen enter/exit transitions, and `rememberReducedMotion()` honoring system animator scale).
   - Upgraded `MomoMascot.kt` with breathing, thinking float & tilt, listening/working/approval halo pulses, celebratory bounce on `HAPPY`/`COMPLETED`, and one-shot rising steam wisps on `COZY → ACTIVE` transitions over the generated VectorDrawables.
2. **Signature floating navigation**
   - Added custom floating pill `MomoNavigationBar` and animated `MomoNavigationItem` (`MomoNavigation.kt`) with animated selection pill, spring icon scale/crossfade, `navigationBarsPadding()`, and `Role.Tab` accessibility semantics.
   - Wired smooth `NavHost` transitions and responsive `NavigationRail` (`>= 600dp`) in `MomoNavShell.kt`.
3. **Expanded reusable component library**
   - Added `MomoButton` & `MomoIconButton` (press-scale feedback), `MomoSectionHeader`, and 3-dot `MomoLoadingIndicator` in `MomoComponents.kt`.
4. **Screen polish**
   - `AssistantScreen`: 3-dot `MomoLoadingIndicator` next to "Thinking…", uncrowded header model pill, starter prompt chips, compact dismissible error banner with Retry & Close, code block copy buttons, rounded pill composer.
   - `OnboardingScreen`: animated page transitions, animated pill dot indicator, `MomoButton`, updated 5-provider copy.
   - `TasksScreen` / `AutomationsScreen`: honest planned-capability layouts with animated Cozy Momo and zero fake items or dead controls.
   - `SettingsScreens`: grouped sections (`AI & Models`, `Privacy & Security`, `Preferences`, `About`), provider `Default` badge, `Cloud`/`Local network` icons, wrapping 5-provider chips, cleartext `http://` warning, and delete action.
5. **Earlier critical fix (`bef374b`)**
   - Fixed Room `INSERT OR REPLACE` cascade delete bug in `ConversationDao` / `ChatRepository` that wiped messages and caused Gemini's `"GenerateContentRequest.contents: contents is not specified"` error.

## Latest automated verification

Command (matches `.github/workflows/ci.yml`):
```bash
./gradlew testDebugUnitTest test lintDebug assembleDebug
```
Result: `BUILD SUCCESSFUL in 1m` (408 tasks, exit code `0`)

| Test suite | Tests | Failures | Errors | Skipped |
|---|---|---|---|---|
| `core:model` `DomainModelsTest` | 4 | 0 | 0 | 0 |
| `core:designsystem` `MomoContrastTest` | 2 | 0 | 0 | 0 |
| `core:security` `SecretRedactorTest` | 3 | 0 | 0 | 0 |
| `ai:api` `ProviderRouterTest` | 5 | 0 | 0 | 0 |
| `ai:openai` `OpenAiProviderTest` | 7 | 0 | 0 | 0 |
| `ai:gemini` `GeminiProviderTest` | 8 | 0 | 0 | 0 |
| `ai:anthropic` `AnthropicProviderTest` | 4 | 0 | 0 | 0 |
| `ai:openrouter` `OpenRouterProviderTest` | 1 | 0 | 0 | 0 |
| `ai:ollama` `OllamaProviderTest` | 2 | 0 | 0 | 0 |
| `app` `AssistantTextFormattingTest` | 3 | 0 | 0 | 0 |
| **Total** | **39** | **0** | **0** | **0** |

Artifact built: `app/build/outputs/apk/debug/app-debug.apk` (18 MB)
Lint report: `app/build/reports/lint-results-debug.html`

## Honest limitations & next steps

- Visual screenshot inspection and physical-device verification of the redesigned floating dock, mascot animations, keyboard insets, and dark/light themes remain unverified until installed on a device or run in an emulator.
- Live API calls against OpenAI, Gemini, Anthropic, OpenRouter, and Ollama have not been re-verified since the CASCADE-delete fix.
- IBM Plex Sans / Mono OFL font TTFs are not bundled yet; system sans/mono fallback is used.
- Ready to tag `v0.1.1` whenever you want GitHub Actions to publish a downloadable pre-release APK with both the Gemini fix and the visual/motion redesign.
