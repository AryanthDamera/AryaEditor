# AryaEditor — Known Bugs and Verification

## Awaiting verification
- [ ] Latest branch CI: unit tests and assembleDebug.
- [ ] Multi-clip playlist playback, reorder/remove and selected-clip trim behavior.
- [ ] Multi-clip Composition export, audio continuity and mixed input format compatibility.
- [ ] Text overlay and rotation in preview and exported output.
- [ ] Recent Projects after app restart and revoked URI permission handling.
- [ ] Export lifecycle, cancellation, storage failure and repeated exports.
- [ ] Short videos, variable frame rate and unusual codecs.

## Previously encountered
- Media3 Effects constructor was called with Kotlin named arguments although it is a Java constructor. Changed to positional arguments: `Effects(emptyList(), buildVideoEffects(...))`. Build verification remains pending.

## Known product gaps
- EditorProjectStore and ProjectHistory are not yet wired to every UI edit action.
- Recent Projects currently stores a name and video URI, not a complete EditorProject snapshot.
- Multi-clip sequence editing is basic; per-clip trim and timeline split UI are incomplete.
- Audio-track editing, transitions, filter controls and export presets remain pending.

## Verification record
- Developer previously reported that import, playback, trim and single-video export worked on their phone.
- Newer text/rotation and multi-clip changes have not yet been confirmed by a successful build or device test.
