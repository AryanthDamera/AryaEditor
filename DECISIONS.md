# AryaEditor — Technical Decisions

## Current decisions
- **Kotlin + Jetpack Compose:** primary app language and UI framework.
- **Media3 ExoPlayer:** preview playback and seeking.
- **Media3 Transformer:** perform actual video export instead of pretending edits are applied.
- **Media3 Effect API:** share video effect definitions between preview and export where supported.
- **Storage Access Framework:** user selects source video without broad storage access.
- **Persistable URI permission:** retain access to the selected source after app restart.
- **MediaStore on Android 10+:** publish completed exports under Movies/AryaEditor.
- **App-specific external Movies directory on Android 8/9:** avoid legacy broad-storage permission requirements.
- **SharedPreferences for interim persistence:** currently only project name and last video URI; replace with a structured project store when multi-clip projects are implemented.
- **MediaMetadataRetriever on Dispatchers.IO:** keep frame extraction off the main thread.
- **Media3 version alignment:** all Media3 modules use 1.11.1 to avoid binary/API mismatch.

## Build verification policy
A feature is not considered complete merely because source code was committed. Require a successful debug build, then verify behavior on a real device or emulator. Keep compile errors and device/runtime defects in BUGS.md until resolved.
