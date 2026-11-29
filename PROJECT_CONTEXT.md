# AryaEditor — Project Context

## Purpose
AryaEditor is an Android video editor built with Kotlin, Jetpack Compose and AndroidX Media3.

## Architecture
- UI and existing editor screen: `app/src/main/java/com/arya/videoeditor/MainActivity.kt`.
- Structured editing model: `EditorProject.kt`.
- Versioned local JSON project persistence: `EditorProjectStore.kt`.
- Bounded immutable undo/redo history core: `ProjectHistory.kt`.
- Playback: Media3 ExoPlayer.
- Export: Media3 Transformer, EditedMediaItemSequence and Composition.
- Thumbnail extraction: MediaMetadataRetriever on Dispatchers.IO.
- Current lightweight home-screen recents: SharedPreferences + JSON in MainActivity.
- Theme: Jetpack Compose Material 3, dark palette with purple accent.

## Implemented in source
- Video import via Storage Access Framework and persisted URI permissions.
- Video thumbnail, preview, play/pause, seeking, speed, mute and volume.
- Filmstrip timeline with tap/drag seeking.
- Trim controls and reset.
- Trimmed-video export to Movies/AryaEditor (MediaStore on Android 10+, app-specific storage on Android 8/9).
- Text overlay and rotation effects for preview/export (build/device verification pending).
- Recent Projects list with reopen, rename and remove actions.
- Multi-clip sequence UI: import multiple videos, reorder, remove and play them as an ExoPlayer playlist.
- Multi-clip export source: ordered EditedMediaItemSequence inside a Media3 Composition; trim is applied to the currently selected clip.
- Pure project model for clip, audio, overlay, filter, transition, canvas and export metadata.
- ProjectStore can save, load, list and delete versioned project JSON locally.
- Bounded undo/redo history core.
- Unit tests for timeline calculations and history behavior.
- GitHub Actions workflow runs unit tests and assembles a debug APK.

## Important distinction
Some model/storage/history classes are foundations and are not yet fully connected to editor controls. Multi-clip preview/export, recent projects, effects and persistence all require successful CI build and device verification before being treated as verified product features.

## Dependencies
Media3 ExoPlayer, UI, Transformer and Effect modules are aligned at 1.11.1. Compose dependencies use the version catalog and Compose BOM.

## Current constraints
The assistant can edit repository files and inspect GitHub Actions, but cannot run Android Studio or physical-device tests locally. Do not claim successful compilation without a green CI result or developer confirmation.
