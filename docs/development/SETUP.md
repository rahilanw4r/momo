# Development Setup

## Current status

Project: **Momo**, at https://github.com/rahilanw4r/Momo. Task IDs keep their `OD-` prefix (see [ADR-008](../decisions/ADR-008-product-rename-to-momo.md)).

The repository currently contains product and engineering specifications. The Android Gradle application foundation is the first implementation milestone and has not yet been delivered.

## Planned prerequisites

- Android Studio stable channel.
- A supported JDK version matching the selected Android Gradle Plugin.
- Android SDK platform and build tools selected by the project.
- Git.

Exact versions will be pinned in the Gradle version catalog and documented here when OD-001 and OD-002 are implemented.

## Planned build and validation commands

```bash
./gradlew clean
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintDebug
```

Expected debug APK path after the app module is implemented:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Secrets

Never place API keys in source files, Gradle files, screenshots, issues, or committed local configuration. Use the app's encrypted credential store for runtime provider keys. CI signing secrets must be stored in GitHub Actions secrets and never committed.

## Device validation

Emulators are useful for fast tests, but Android automation, background execution, OEM battery restrictions, and permission behavior must also be validated on physical devices.
