# Magisk/root fork

Branch: `magisk-root` (started from `master` after checkpoint-10).

The default LensLock build stays non-root. This branch is an optional, separately
distributed fork for rooted devices.

## Goals

- Add root capabilities without changing the recording/encoding algorithms.
- Keep root code isolated and opt-in; fail closed when `su` is unavailable.
- Use a separate application ID (`com.lenslock.root`) and label (`LensLock Root`)
  so both builds can be installed side by side.
- Never expose root commands over the LAN dashboard or any network API.

## Implemented

- Global volume-key triggers while the app is in the background.
- Root setup grants app permissions and enables both accessibility services.
- Trigger actions for recording, camera, torch, screenshot, lock, mute and open-app.
- Mode-aware recording triggers for Camera, Screen and Mic.

## Safety rules

- No root calls in `master`.
- Root is requested only when a root-only feature is used.
- Validate every command; never concatenate untrusted input into a shell string.
- Record an explicit audit log of root actions.
- Keep the default app's non-root behavior unchanged.

## Distribution

Root builds cannot ship through Play Store. Distribute as a sideloaded APK or
Magisk module, with GPL-3.0 source available as required.

## Current implementation

- Separate app identity: `com.lenslock.root` (debug: `com.lenslock.root.beta`).
- Separate public storage folder: `LensLockRoot`.
- `RootManager` with `su` detection, fixed internal commands and setup permissions.
- `HardwareTriggerService` accessibility trigger router.
- Root status, setup and trigger mappings live under Settings → Advanced → Hardware
  Triggers.

## Testing

Test only on a rooted device or Magisk-enabled emulator. Verify `su -c id`
returns `uid=0` before testing root features. The current emulator has Magisk
and working `su`.

## Branch workflow

Periodically merge `master` into `magisk-root` to pick up non-root fixes. Avoid
rebasing a shared/pushed root branch unless a force-push is acceptable.
