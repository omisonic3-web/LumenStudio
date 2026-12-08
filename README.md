# LUMEN VIDEO STUDIO

Version **0.4.0** (versionCode 4).

Lumen Video Studio is an offline-capable Android video-editing foundation built with Kotlin, Jetpack Compose, Room, Hilt, and AndroidX Media3.

## Current capabilities

- Create, rename, delete, and persist named projects locally with Room; deleting a project never deletes its original media files.
- Import one or more videos through Android's document picker. Lumen retains read access to selected document URIs and never copies, moves, or deletes the source files.
- Browse and reorder project clips, and play the selected trimmed clip in an ExoPlayer preview.
- Set a clip's start and end points; trim edits are saved in the project database.
- Export the ordered project clips, applying each saved trim range, as a sequential MP4 composition through Media3 Transformer and Android's document picker.
- Save transitions, per-clip filters, brightness keyframes, clip volume, text overlays, background audio tracks, fade settings, and export profiles in the local project database.
- Preview selected clip trims, filters, brightness, and volume in ExoPlayer; timed text overlays are also shown over the selected clip preview.
- Import local audio tracks and mix them in parallel with the video in Media3 composition exports. Each track has independent volume and fade processors for supported PCM audio; source files are never modified.
- Import project photographs into a Room-backed media library with lightweight thumbnails and metadata; add selected photos to the montage as 5-second still-image clips. Removing a library item never deletes the original file.
- Adjust background audio track volume and fade-in/fade-out timing; export progress is reported by Media3 Transformer and can be cancelled.
- Reopen saved projects after leaving the editor or restarting the app.

The app does not request network access. Locally stored videos can be edited without a connection; access to a URI backed by a cloud document provider depends on that provider and may require connectivity.

## Current limitations

This is an advanced editing vertical slice, not yet a complete nonlinear editor. The timeline supports ordered clips and per-clip trimming, but composition playback uses the ExoPlayer preview for the selected clip while export uses a Media3 composition for the full ordered montage. Text overlays are static-positioned and timed in the composition. Fade transitions are implemented as fade-to/away-from-black brightness matrices and are not a general crossfade API. Audio mixing supports imported tracks, track/clip volume, and PCM16 fade processors where Transformer exposes that format. Other audio encodings may be transcoded or may not apply fades. The UI includes grayscale, inversion, brightness, keyframe endpoints, 720p/1080p/original export profiles, export cancellation, and project restoration through SavedStateHandle plus Room. Overlay positioning and advanced keyframe curves remain limited. Automated builds and unit tests do not replace playback/export checks on physical Android devices.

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

Install JDK 17 and Android SDK 36. Gradle 8.13 is downloaded automatically by the checked-in wrapper. From the repository root run:

```shell
./gradlew :domain:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

On Windows PowerShell use:

```powershell
.\gradlew.bat :domain:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Open the repository root in Android Studio and allow Gradle sync to use the wrapper. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions runs the same checks for pushes and pull requests targeting `main`, and publishes the debug APK as a workflow artifact.

## License

Apache License 2.0. See [LICENSE](LICENSE). Third-party dependencies retain their respective licenses; see [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
