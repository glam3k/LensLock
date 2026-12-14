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

## Candidate features

- Global volume-key triggers while the app is in the background.
- Privileged file operations and silent media-store refresh.
- Optional silent update/install flows.
- System-level controls that are impossible with normal app permissions.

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
- Minimal `RootManager` with `su` detection and a fixed `id` check.
- Root status is visible in Settings → Advanced → Hardware Triggers.

## Testing

Test only on a rooted device or Magisk-enabled emulator. Verify `su -c id`
returns `uid=0` before testing root features. The current emulator has Magisk
and working `su`.

## Branch workflow

Periodically merge `master` into `magisk-root` to pick up non-root fixes. Avoid
rebasing a shared/pushed root branch unless a force-push is acceptable.
