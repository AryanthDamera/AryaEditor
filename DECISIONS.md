# AryaEditor — Technical Decisions

- **Kotlin + Jetpack Compose:** primary language and UI framework.
- **Media3 ExoPlayer:** preview playback and playlist sequencing.
- **Media3 Transformer:** actual media processing and export.
- **Media3 Composition API:** concatenate ordered EditedMediaItemSequence entries and support later multi-track composition.
- **Media3 Effect API:** use shared video-effect definitions for preview and export where API support permits.
- **Storage Access Framework:** import source media without broad storage permissions.
- **Persistable URI permissions:** retain access to imported source media after restart.
- **MediaStore on Android 10+:** publish exports under Movies/AryaEditor.
- **App-specific external Movies directory on Android 8/9:** avoid legacy broad-storage permission.
- **MediaMetadataRetriever on Dispatchers.IO:** keep thumbnail extraction off the main thread.
- **Versioned JSON project model:** store project edit metadata and URI references without copying source media.
- **Bounded immutable ProjectHistory:** cap undo history to avoid unbounded memory growth; new edits after undo discard redo history.
- **Media3 modules pinned to 1.11.1:** keep ExoPlayer, UI, Transformer and Effect artifacts aligned.
- **Build verification policy:** source commits are not proof of a working app. Require green CI and device verification.

## Current implementation caveat
The project model, JSON store and history core exist but still need full integration with Compose editing actions and UI. Multi-clip playlist/export code is implemented in source but not yet verified by CI/device.
