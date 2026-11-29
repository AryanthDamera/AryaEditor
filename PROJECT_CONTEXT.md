# AryaEditor — Project Context

## Purpose
AryaEditor is an Android video-editing application built with Kotlin and Jetpack Compose. The current app is a single-screen editor prototype with Media3 playback and export.

## Architecture
- UI: Jetpack Compose in `app/src/main/java/com/arya/videoeditor/MainActivity.kt`.
- Playback: AndroidX Media3 ExoPlayer and PlayerView.
- Editing/export: AndroidX Media3 Transformer and Effect APIs.
- Thumbnails: `MediaMetadataRetriever` on `Dispatchers.IO`.
- Lightweight persistence: SharedPreferences for project name, last imported video URI and a JSON-backed recent-project list.
- Theme: Compose Material 3, dark editor palette.

## Current implementation
- Open a video using Storage Access Framework `OpenDocument`.
- Persist read permission for the selected video URI.
- Show a thumbnail and embedded video preview.
- Playback, pause, ±5 second seek, speed presets, mute and volume.
- Timeline slider and thumbnail filmstrip with tap/drag seeking.
- Trim range selection and reset.
- Export trimmed video using Media3 Transformer.
- Save exports to `Movies/AryaEditor` on Android 10+; app-specific Movies folder on older supported Android versions.
- Text overlay and rotation controls are implemented in the current branch; compile/runtime verification is pending.

## Dependencies
Media3 modules are pinned consistently to 1.11.1: ExoPlayer, UI, Transformer and Effect. Compose dependencies are managed through the version catalog and Compose BOM.

## Current limitations
- The app currently edits one source video at a time.
- "Recent Projects" is currently a placeholder, not a real project browser.
- Project name and last video URI are persisted, but a complete editable project model is not.
- No multi-clip timeline, audio track editor, transitions, undo/redo, or export presets yet.
- Android Gradle builds and device tests must be run in Android Studio or CI; code changes alone are not proof of a working feature.
