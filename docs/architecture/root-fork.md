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

## Hardware trigger semantics (master feature)

Actions are idempotent (no restarts, no stacked recorders, no error toasts), and
the haptic reports the **resulting end state**, even when the request was a
no-op. So Start while already recording still plays the Recording pattern, and
Stop while idle plays the Not-recording pattern.

- Start recording: starts the selected mode only when idle. If any recording is
  already active it is a safe no-op, ending in the Recording state.
- Stop recording: stops the selected mode only if it is active. When idle it is
  a safe no-op: no service is started; end state is Not recording (or Recording
  if another mode is still active).
- Toggle recording: stops when the selected mode is active; starts when idle;
  no-op if a different mode is already recording (Recording state).
- Switch camera: persists the opposite camera when idle; asks the recording
  service to swap live while recording. The haptic reflects the resulting
  lens (Back vs Front). Dual mode has no "other" camera: safe no-op, silent.
- Mute / unmute: no-op when already in that state; the haptic still reports
  Muted / Unmuted. Toggle mute always flips it.
- Screen capture start still needs Android's MediaProjection consent; the
  transparent consent activity runs in its own task and stays silent.
  Idle still-photo capture uses a CameraX activity in its own task.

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
