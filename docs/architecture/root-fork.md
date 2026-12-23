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

## Implemented on this branch

- Separate root build identity: `com.lenslock.root` (debug `com.lenslock.root.beta`),
  label "LensLock Root", launcher icon and `LensLockRoot` storage slug.
- `RootManager` with `su` detection and a fixed `id` status check.
- One-tap Root setup in Settings → Hardware Triggers: enables the hardware-trigger
  and screenshot accessibility services, grants app permissions, special app-ops
  and the battery whitelist.

## Shared with master

- Hardware triggers (service, mappings, silent dispatch, per-outcome end-state
  haptics) and recording-pulse haptics ship in `master`; every build has them.
- They use AccessibilityService and Vibrator APIs and need no root. Enabling the
  accessibility services manually in Android settings works without root.

## Hardware triggers

Hardware triggers, their end-state haptics and the recording pulse are general
features shared with `master`. See
[Hardware Triggers](hardware-triggers.md) for triggers, actions, semantics and
haptic configuration.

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

`master` owns all general app work. `magisk-root` is `master` plus root-only
commits; keep it rebased on `master` (`git rebase master` on `magisk-root`) and
force-push with lease. If a mixed change is needed, split the general hunks onto
`master` first and keep only the root-specific hunks on `magisk-root`.
