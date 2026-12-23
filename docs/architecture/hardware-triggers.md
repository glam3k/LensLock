# Triggers

Optional shortcuts that run LensLock actions from the volume keys (via Android's
accessibility key filtering) or from external automation apps such as Key Mapper
(via opt-in broadcasts). Volume-key triggers work while LensLock is in the
background and, by default, on the lock screen (configurable with **Allow while
locked**). LensLock itself uses standard Android APIs (`AccessibilityService`,
foreground services, broadcasts, `Vibrator`) and needs **no root**. External
automation apps may use root or Shizuku for their own key capture while the
display is off.

- Settings screen: **Settings → Triggers**
- Related: [Microphone Recording](mic-recording.md), [Media Index](media-index.md)

---

## Setup

1. Open **Settings → Triggers**.
2. Tap **Accessibility access** and enable **LensLock** in Android's
   accessibility settings.
3. Grant camera/microphone/notifications (and whatever else the actions you use
   need).
4. Optional: enable **Screenshot access** in Permissions & Access if you want the
   Take screenshot trigger.
5. Turn on **Enable volume-key triggers** and map the triggers you want.
6. Choose **Allow while locked** (on by default) to control whether volume-key
   triggers are honored while the keyguard is locked.
7. Optional: enable **External trigger broadcasts** under **External triggers**
   to let automation apps run the same actions.

---

## Triggers available

| Trigger | How it fires | Notes |
|---|---|---|
| **Volume Down** | Press Volume Down twice within **420 ms** | The first press behaves normally (volume step); the second press is consumed when a mapping is set |
| **Volume Up** | Press Volume Up twice within **420 ms** | Same as above |
| **Both volumes** | Press Volume Up and Volume Down within **240 ms** of each other (either order) | Checked before the single-key double-tap match |

Details:

- Only volume keys are used; the physical power key is never intercepted, and
  there is no screen-off or lock-device action.
- Auto-repeat key events (`repeatCount > 0`) are ignored.
- A trigger only fires when the **Enable volume-key triggers** switch is on,
  the accessibility service is enabled and that trigger is mapped to an action
  other than **None**.
- While the device is locked, triggers only fire when **Allow while locked** is on.
  When it is off, volume keys behave normally on the lock screen.
- The service asks Android for key-event filtering
  (`FLAG_REQUEST_FILTER_KEY_EVENTS`); the config XML uses
  `canRequestFilterKeyEvents="true"` and no window-content access.

---

## Actions available

Each trigger maps to one action. Recording actions are **explicit per recorder**
— there are separate action values for Camera, Screen and Mic, so a trigger's
meaning never depends on the app's currently selected mode.

| Action | What it does |
|---|---|
| **None** | Trigger disabled; its haptic rows are hidden |
| **Start camera recording** | Starts single or Dual PiP camera recording. Safe no-op reporting **Recording** if any recording is already active |
| **Stop camera recording** | Stops the camera recorder if active. Safe no-op otherwise; reports **Not recording**, or **Recording** if another recorder is still active |
| **Toggle camera recording** | Stops camera recording when active, starts it when idle; no-op **Recording** if another recorder is active |
| **Start screen recording** | Launches Android's MediaProjection consent activity in a separate task; stays silent until recording actually starts. Safe no-op **Recording** if anything is already recording |
| **Stop screen recording** | Stops `ScreenRecordingService` if active; safe no-op otherwise |
| **Toggle screen recording** | Stops screen recording when active, otherwise starts the consent flow; no-op **Recording** if another recorder is active |
| **Start mic recording** | Starts the microphone recorder directly. Safe no-op **Recording** if anything is already recording |
| **Stop mic recording** | Stops the microphone recorder if active; safe no-op otherwise |
| **Toggle mic recording** | Stops mic recording when active, starts it when idle; no-op **Recording** if another recorder is active |
| **Take photo** | While a camera recording is running: asks the recording service to capture a photo. Otherwise captures a still through the CameraX photo activity (runs in its own task so LensLock's existing task is not brought forward) |
| **Switch camera** | Idle: flips the saved lens between Back and Front for the next recording. Camera recording (single lens): swaps live without stopping the file. Dual camera selected: safe no-op (stays silent) |
| **Take screenshot** | Broadcasts to the screenshot accessibility service (`FadRecScreenshotAccessibilityService`). Requires Screenshot access to be enabled too, otherwise silent no-op |
| **Open LensLock** | Launches the app normally. Does not bypass the lock screen |
| **Mute microphone** | Sets the target recorder's mute state to muted (idempotent) |
| **Unmute microphone** | Sets the target recorder's mute state to unmuted (idempotent) |
| **Toggle microphone mute** | Flips the target recorder's mute state |

### Recording targets and mute behaviour

| Family | Actions | Service | Mute state | Start behaviour |
|---|---|---|---|---|
| **Camera** | Start / Stop / Toggle camera recording | `RecordingService`, or `DualCameraRecordingService` when the selected lens is Dual PiP | audio-muted preference | Starts camera foreground service directly |
| **Screen** | Start / Stop / Toggle screen recording | `ScreenRecordingService` | screen-recording muted preference | Launches MediaProjection consent in a separate task; silent until granted |
| **Mic** | Start / Stop / Toggle mic recording | `MicRecordingService` | `MicRecordingState` mute flag | Starts mic foreground service directly |

Mute actions apply to the **active recorder** (Mic → Screen → Camera priority if
more than one is somehow active), or to the app's selected recording mode when
nothing is recording.

Other action details:

- **No foregrounding:** actions are dispatched directly to services or broadcast
  receivers; no translucent activity is launched, so an existing LensLock task is
  not pulled to the front. The only activity launches are Open LensLock (on
  purpose), the MediaProjection consent flow and idle still-photo capture (the
  latter two run in their own task).
- **Safe no-ops:** starting while recording never restarts or stacks recorders,
  and stopping while idle never starts a service or shows an error toast.
- **Toggles:** each Toggle recording action affects only its own recorder; toggle
  mute flips the target recorder's mute.

---

## Haptics: end-state feedback

Each trigger row in Settings can play an optional haptic confirmation when its
action resolves. Haptics are **per resulting end state**, not one generic
"success" buzz, so the pulse tells you what state the device ended in even when
the request was a no-op.

### Which outcomes have patterns

| Action group | Outcome rows in Settings | Example |
|---|---|---|
| Camera / Screen / Mic Start, Stop or Toggle recording | **Haptic · Recording**, **Haptic · Not recording** | Start while already recording still plays **Recording**; Stop while idle plays **Not recording** |
| Switch camera | **Haptic · Back camera**, **Haptic · Front camera** | Tells you which lens is selected/active after the switch |
| Mute / Unmute / Toggle mute | **Haptic · Muted**, **Haptic · Unmuted** | Pressing Mute when already muted confirms **Muted** |
| Take photo, Take screenshot, Open LensLock | Single **Haptic feedback** row | Plays on successful dispatch |

Assignment of outcomes:

- Recording actions resolve to **Recording** whenever any recording is active
  after the call (including already-recording no-ops and another mode still
  recording), otherwise **Not recording**.
- Mute actions resolve to the target state after applying the request.
- Switch camera resolves to the resulting lens. Dual mode cannot switch and
  stays silent.
- Single-outcome actions stay silent when they cannot execute (screenshot access
  disabled, screen-consent flow launched, exception).
- Changing a trigger's action updates its haptic rows immediately; choosing
  **None** hides them.

### Pattern choices (per outcome row)

| Pattern | Behaviour |
|---|---|
| **Off** | No feedback (default for every slot) |
| **Tick** | Light predefined tick (`EFFECT_TICK`), repeated **1–5** times |
| **Click** | Firmer predefined click (`EFFECT_CLICK`), repeated **1–5** times |
| **Vibration** | One continuous vibration, **10–1000 ms** (default 80 ms) |

- Picking Tick or Click opens a number wheel for the repeat count (1–5). Pulses
  are spaced 90 ms (tick) or 130 ms (click).
- Picking Vibration opens a number wheel for duration with a live preview button.
- After choosing a pattern the configured pattern plays as a preview; the row
  shows a summary such as `Click × 2` or `Vibration · 80 ms`.
- Predefined Android `EFFECT_TICK` / `EFFECT_CLICK` effects are used on Android
  10+; older API levels fall back to short one-shot vibrations.
- All haptics respect the app-wide **Settings → Haptics** master switch. When that
  master is off, nothing vibrates.
- Legacy style values (`double_click`, `short_vibration`, `long_vibration`) are
  mapped onto the current model on read.

---

## External trigger broadcasts

Besides the accessibility volume-key service, LensLock exposes an **opt-in**
broadcast API so other automation tools can execute the same actions (including
from a remapper that captures hardware keys itself while the screen is off).

- Enable **Settings → Triggers → External triggers → External trigger
  broadcasts** (off by default). When disabled, the receiver ignores broadcasts.
- The receiver is independent of the **Enable volume-key triggers** master
  switch: external broadcasts still run when LensLock's own volume-key handling
  is turned off.
- Broadcast action: `com.lenslock.action.TRIGGER`
- Receiver component (for explicit intents):
  `com.fadcam.triggers.ExternalTriggerReceiver`
- Required string extra `trigger_action` — one of:
  `start_camera_recording`, `stop_camera_recording`, `toggle_camera_recording`,
  `start_screen_recording`, `stop_screen_recording`, `toggle_screen_recording`,
  `start_mic_recording`, `stop_mic_recording`, `toggle_mic_recording`,
  `take_photo`, `switch_camera`, `screenshot`, `open_app`, `mute_audio`,
  `unmute_audio`, `toggle_mute`.
- Optional string extra `trigger_profile` — `external_trigger` (default),
  `trigger_volume_down_double`, `trigger_volume_up_double` or
  `trigger_both_volumes`. This picks which haptic profile is played after the
  action resolves.

The same `TriggerActionExecutor` runs accessibility triggers and external
broadcasts, so safe no-ops, outcome reporting, mode routing and activity/FGS
dispatch behave identically.

### External broadcast haptics

External broadcasts have their own outcome haptic profile in
**Settings → Triggers → External broadcast haptics**:

| Row | Outcome | Used by |
|---|---|---|
| **Haptic · Recording** / **Haptic · Not recording** | `RECORDING` / `IDLE` | Camera, Screen and Mic start/stop/toggle actions |
| **Haptic · Back camera** / **Haptic · Front camera** | `CAMERA_BACK` / `CAMERA_FRONT` | Switch camera |
| **Haptic · Muted** / **Haptic · Unmuted** | `MUTED` / `UNMUTED` | Mute, unmute, toggle mute |
| **Haptic feedback** | `OK` | Take photo, Take screenshot, Open LensLock |

Each row is configured identically to hardware trigger feedback: Off / Tick /
Click / Vibration, repeat count 1–5 for tick/click, duration 10–1000 ms for
vibration, previews while configuring, all gated by the app-wide Haptics master
switch. Passing `trigger_profile` lets a caller reuse one of the hardware
trigger profiles' outcome haptics instead (for example mapping a physical
volume-down double-press through the same feedback as LensLock's own Volume
Down trigger).

### Sending a broadcast

```bash
# Debug package after enabling External trigger broadcasts in Settings
adb shell am broadcast -a com.lenslock.action.TRIGGER -p com.lenslock.beta \
  --es trigger_action toggle_camera_recording \
  --es trigger_profile external_trigger

# Another action example
adb shell am broadcast -a com.lenslock.action.TRIGGER -p com.lenslock.beta \
  --es trigger_action switch_camera \
  --es trigger_profile trigger_both_volumes
```

Release builds use package `com.lenslock`. Automation apps can use the same
action/extras through Tasker's Send Intent (target: broadcast receiver),
MacroDroid, Key Mapper, or a shell/root helper. The caller handles capturing
the physical keys; LensLock's receiver only executes the action.

### Key Mapper setup

Key Mapper has no LensLock-specific action; use **Actions → Send intent** with
target **Broadcast receiver**, the action/package above, and String extras
`trigger_action` and optionally `trigger_profile`.

For screen-off volume keys, grant Key Mapper root (or Shizuku) and start
**Expert Mode**, record the volume double-press trigger in Expert Mode, and
either add a **Screen off** constraint (split with LensLock's screen-on
accessibility triggers) or turn **Enable volume-key triggers** off and let Key
Mapper handle every state. Root is only needed by Key Mapper for key capture.

The receiver is exported and opt-in (disabled by default); when enabled, any
installed app can send the broadcast. Turn the setting off if not using an
automation app.

> **Execution context:** the receiver runs in the LensLock process. Actions
> that need to start a foreground service (recording/mic/screen) are subject to
> Android's background foreground-service start rules. Keep LensLock exempt
> (for example its accessibility service enabled, battery optimization
> unrestricted, or overlay permission granted) if starting a recording while
> the app is in the background is blocked on your device. Preference-only
> actions such as switch camera and mute state changes work without that.

---

## Recording pulse (Settings → Haptics)

Separate from trigger feedback, an optional periodic tactile reminder can fire
while something is recording. It lives in **Settings → Haptics → While recording**
with two independent profiles:

| Profile | Applies to |
|---|---|
| **Video recordings** | Camera (single + dual) and Screen recording |
| **Audio recordings** | Microphone recording |

Each profile has a pattern (Off / Tick / Click / Vibration with count or
duration) and an **Interval** in seconds from **5–600 s** (default **30 s**). The
interval row is visible only while the profile is enabled.

Timing rules:

- First pulse fires one full interval after recording actually starts (never
  immediately).
- Only counts while actively recording. **Pause** suspends the pending pulse;
  **resume restarts** the interval from zero.
- **Stop** or service destruction cancels the pending pulse.
- Preview-only mode and failed starts do not arm the timer.
- Changing the interval/pattern while recording reschedules from then on.
- Respects the Haptics master switch. Runs on the recording process's main
  looper (`Handler.postDelayed`), so no extra service or wake lock is needed.

---

## Lock screen and background

- Enabled accessibility services stay bound across the keyguard, and volume-key
  filtering receives hardware volume keys without LensLock being in front.
- Starting recording uses foreground services. Accessibility services are
  system-bound, so the platform permits background foreground-service starts.
- **Allow while locked** (default on) gates key-event handling on
  `KeyguardManager.isDeviceLocked()`. When off, events return unhandled so the
  system keeps its normal lock-screen volume behavior and no trigger runs.
- Secure keyguard rules still apply: no action unlocks the device or bypasses
  the lock screen, and secure surfaces/screenshots may be restricted by Android.
- The power key is never delivered to accessibility services; there is no
  screen-off trigger or Lock-device action.

---

## Architecture and implementation

| Component | Responsibility |
|---|---|
| `HardwareTriggerService` (`app/src/main/java/com/fadcam/triggers/`) | AccessibilityService for volume-key triggers. Filters volume keys in `onKeyEvent`, applies the lock-screen gate, resolves timing and calls the shared action executor. Class name kept for compatibility with Android's stored enabled-service component name |
| `TriggerActionExecutor` | Shared implementation of every trigger action, outcome code and end-state haptic playback; used by both accessibility triggers and external broadcasts |
| `ExternalTriggerReceiver` | Opt-in exported `BroadcastReceiver` for `com.lenslock.action.TRIGGER`; executes `trigger_action` via the shared executor and plays the chosen haptic profile |
| `TriggerPrefs` | Trigger preferences (legacy `hardware_triggers` SharedPreferences file name, kept for upgrade compatibility): volume-key master switch, Allow-while-locked, external API opt-in, per-trigger actions, per-outcome haptic style/count/duration (including the `external_trigger` profile) and legacy mapping |
| `TriggersFragment` + `fragment_settings_triggers.xml` | Settings UI under **Triggers**: volume-key controls, mappings, external broadcast switch, dynamic outcome rows, pickers and previews |
| `res/xml/volume_key_trigger_service.xml` | Accessibility service capability declaration (key-event filtering, no window content) |
| `HapticFeedbackPlayer` (`com.fadcam.haptics`) | Shared haptic playback (predefined ticks/clicks, repeated sequences, timed vibration), master-switch aware |
| `RecordingHapticPulse`, `RecordingPulsePrefs` | Recording reminder scheduler and its two profiles |
| Recording services | `RecordingService`, `DualCameraRecordingService`, `ScreenRecordingService`, `MicRecordingService` call the pulse scheduler on start/pause/resume/stop |
| `ServiceUtils.isServiceRunning(Context, String)` | Class-name lookup so shared code can check full-flavor services without compile-time references |

Flow:

```
KeyEvent (volume) ──► HardwareTriggerService.onKeyEvent
                         ├─ enabled + Allow-while-locked gate (KeyguardManager)
                         ├─ timing / match trigger mapping
                         └─ performAction(action) ──► outcome (Recording/Idle/…)
                                                       ├─ dispatch service intent / broadcast / prefs
                                                       └─ HapticFeedbackPlayer.play(outcome slot)

RecordingService / ScreenRecordingService / MicRecordingService
  └─ start/pause/resume/stop ──► RecordingHapticPulse (interval timer)
                                     └─ HapticFeedbackPlayer.play(profile slot)
```

Preference keys:

- Per trigger: `trigger_volume_down_double`, `trigger_volume_up_double`,
  `trigger_both_volumes`. Master switch key `enabled`; lock-screen gate key
  `allow_when_locked` (default true).
- Per outcome slot, the haptic settings are stored under
  `<slotKey>_haptic` (style), `<slotKey>_haptic_count`, `<slotKey>_haptic_duration_ms`.
  Slot suffixes are `_recording`, `_idle`, `_camera_back`, `_camera_front`,
  `_muted`, `_unmuted`; single-outcome actions use the trigger key itself.

---

## Permissions and special accesses

None of these need root; they are normal Android consents/special accesses:

- **Accessibility service** — required to read volume keys globally.
- **Screenshot accessibility service** — required only for Take screenshot.
- **Camera / Microphone / Notifications** — runtime permissions for recording
  and photo actions.
- **All files access** (`MANAGE_EXTERNAL_STORAGE`) — needed by the app's
  Save/Move to Gallery destination, not by the trigger itself.
- **Display over other apps** — needed by overlay-based features such as FadRec
  annotations.
- **Battery optimization whitelist** — optional reliability improvement.

---

## Known limitations

- Only volume-button chords exist as triggers; the physical power key is not
  interceptable.
- Screen recording cannot start fully silently: Android requires MediaProjection
  consent each session, which opens in its own task.
- Idle still-photo capture uses the CameraX activity in a separate task because
  it needs an activity lifecycle.
- Switching camera in Dual mode is a silent no-op (there is no single "other"
  lens).
- Lockscreen key delivery (with Allow while locked on), and camera/microphone
  capture while locked, depend on the device's Android accessibility and
  foreground-service policies; verify on the target device.
