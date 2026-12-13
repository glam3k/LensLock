# Deferred features

LensLock is a stripped-down fork of LensLock. Some upstream features are not shipped
yet. They are intentionally **not surfaced in the UI** so the app stays focused on
the core private-recording workflow; the dead "Soon" badges and placeholder rows
have been removed from Settings.

## Recording automation

| Feature | Intended behaviour |
|---------|--------------------|
| Thermal Guardian | Auto-adjust recording settings to prevent overheating. |
| Audio Vision | Start recording when sound above a threshold is detected. |
| Scheduled Recording | Auto start and stop recording at configured times. |

## Profiles

Save and load named recording presets (resolution, bitrate, exposure, etc.) and
switch between them instantly. Not implemented.

## Mini apps

Only two mini apps are shipped: **Torch** and **QR Scanner**. The rest are
deferred and no longer listed in Settings:

- Compass
- Sound Meter
- Sensor Dashboard
- Speedometer
- Clinometer
- Pedometer
- Metal Detector
- Parking Marker
- QR Generator

The sidebar mini-app section lists the same two shipped tools only. The old
reorder/info/"See all" surface was removed along with the placeholder rows.

## Modes

- **FadMic** (microphone-only recording) is a placeholder mode. The Mic segment is
  hidden in the mode switcher; only Camera and Screen are exposed.

## Removed fork-specific features

- **Update checking** (GitHub Releases feed, the Settings toggle and the About
  "Check for updates" button) is removed. There is no public release feed for
  LensLock; re-add `UpdateCheckService` and the sheets if a feed is published.

## Re-enabling a feature

Add the UI entry back only after the feature is implemented end to end. Keep the
Settings layout, the feature's fragment/activity, and the relevant strings in
sync, and remove the entry from this list.
