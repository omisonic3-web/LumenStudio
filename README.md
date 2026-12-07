# LUMEN VIDEO STUDIO

Professional Android video editor — offline-first, Kotlin and Jetpack Compose.

## Project status

**Stage 1 — Android project foundation.** The repository is being initialized with a modular architecture and a first dashboard shell. Media import, persistent projects, timeline editing, rendering and export are planned for later stages.

## Technology baseline

- Kotlin 2.2.21
- Android Gradle Plugin 8.13.2
- Gradle 8.13
- JDK 17
- Android SDK 36; minimum Android 8.0 (API 26)
- Jetpack Compose / Material 3
- Hilt, Room, DataStore and AndroidX Media3

## Build

Open the repository root in Android Studio, use JDK 17 for Gradle, install Android SDK 36, sync Gradle, then run:

```bash
./gradlew :app:assembleDebug
```

On Windows:

```powershell
.gradlew.bat :app:assembleDebug
```

## License

Apache License 2.0. See [LICENSE](LICENSE). Third-party dependencies retain their respective licenses; see [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

## Current limitation

This is an initial project foundation, not a finished video editor. Build verification must be performed by Android Studio or GitHub Actions after dependency resolution.
