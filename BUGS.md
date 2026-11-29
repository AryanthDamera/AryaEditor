# AryaEditor — Known Bugs and Verification

## Open / awaiting verification
- [ ] Verify Recent Projects reopen correctly after app restart and handle revoked source URI permissions gracefully.
- [ ] Build the current branch after the Media3 Effects constructor fix.
- [ ] Verify the text overlay appears in preview and is burned into exported output.
- [ ] Verify all rotation choices in preview and exported output.
- [ ] Verify export cancellation/lifecycle behavior and failure messaging.
- [ ] Verify trim boundaries on short videos and videos with unusual frame rates/codecs.

## Previously encountered
- **Kotlin named arguments used with Java Effects constructor.** Compiler reported named arguments are prohibited and could not resolve `audioProcessors` / `videoEffects`. Corrected to positional arguments:
  `Effects(emptyList(), buildVideoEffects(...))`.
  Status: source correction committed; build verification pending.

## Known product limitations (not necessarily defects)
- Recent Projects UI is a placeholder.
- Only one video clip can be edited at a time.
- Project persistence is not yet a real editable project format.
- No audio-track editing, transitions, undo/redo or export quality controls.

## Test record
- Developer previously reported the import, playback, trim and export core flow worked on their phone.
- Latest text overlay/rotation bundle has not yet been confirmed by a successful build/device test.
