# AryaEditor — Feature Status

Status definitions: **Implemented** means code exists; **Verified** means a successful build/device test has been reported. Do not treat implemented as verified.

## Implemented; previously reported working by the developer
- [x] Import a video through the system document picker.
- [x] Persist access to the selected video URI.
- [x] Video thumbnail and preview playback.
- [x] Play/pause and playback position display.
- [x] Timeline seek slider.
- [x] Thumbnail filmstrip and tap/drag seeking.
- [x] Trim start/end selection and reset.
- [x] Playback speed presets (0.5x, 1x, 1.5x, 2x).
- [x] Mute and volume control.
- [x] Quick seek backward/forward by five seconds.
- [x] Trimmed-video export using Media3 Transformer.
- [x] Export saving to device storage.
- [x] Project name and last selected video URI persistence.

## Implemented in current branch; verification pending
- [x] Persistent Recent Projects list (up to 10 entries).
- [x] Reopen a recent video project from the home screen.
- [x] Rename projects and keep the recent-project entry synchronized.
- [x] Remove entries from the recent-project list.
- [ ] Text overlay in preview/export.
- [ ] Rotation (0°, 90°, 180°, 270°) in preview/export.
- [ ] Latest Media3 Effects constructor correction.
- [ ] Automated Android debug build workflow.

## Pending roadmap
1. Stabilize build, preview, trim and export.
2. Multi-clip timeline: add, remove, reorder and split clips.
3. Crop, flip and aspect-ratio controls.
4. Brightness, contrast, saturation and filter effects.
5. Text styling, positioning and multiple overlays.
6. Audio import, trimming, volume and fades.
7. Clip transitions and basic animations.
8. Export presets for resolution, frame rate and bitrate.
9. Real project save/load and recent-project browser.
10. Undo/redo, accessibility, performance and error handling.

## Rejected / not currently planned
- No feature has been formally rejected yet. Keep speculative features out of the implementation until core editing is stable.
