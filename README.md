# LUMEN VIDEO STUDIO

Lumen Video Studio is an offline-capable Android video-editing foundation built with Kotlin, Jetpack Compose, Room, Hilt, and AndroidX Media3.

## Current capabilities

- Create and persist named projects locally with Room.
- Import one or more videos through Android's document picker. Lumen retains read access to selected document URIs and never copies, moves, or deletes the source files.
- Browse and reorder project clips, and play the selected trimmed clip in an ExoPlayer preview.
- Set a clip's start and end points; trim edits are saved in the project database.
- Export the ordered project clips, applying each saved trim range, as a sequential MP4 composition through Media3 Transformer and Android's document picker.
- Reopen saved projects after leaving the editor or restarting the app.

The app does not request network access. Locally stored videos can be edited without a connection; access to a URI backed by a cloud document provider depends on that provider and may require connectivity.

## Current limitations

This is an early editing vertical slice, not yet a complete nonlinear editor. The current timeline is an ordered clip list with per-clip trimming; it does not yet support transitions, text and graphic overlays, color effects, audio-track mixing, or export profiles. Automated builds and unit tests do not replace playback/export checks on physical Android devices.

## Technology baseline

- Kotlin 2.2.21
- Android Gradle Plugin 8.13.2
- Gradle 8.13
- JDK 17
- Android SDK 36; minimum Android 8.0 (API 26)
- Jetpack Compose / Material 3
- Hilt and Room
- AndroidX Media3 ExoPlayer and Transformer

## Build and verification

Install JDK 17, Gradle 8.13, and Android SDK 36, then run from the repository root:

```shell
gradle :domain:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The GitHub Actions workflow runs the same test, lint, and build checks for pushes and pull requests targeting `main`, and publishes the debug APK as a workflow artifact. No Gradle wrapper scripts are currently checked in.

## License

Apache License 2.0. See [LICENSE](LICENSE). Third-party dependencies retain their respective licenses; see [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
