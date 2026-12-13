# Deferred features

LensLock is a stripped-down fork of FadCam. Some upstream features are not shipped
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

The sidebar still carries a few of these behind a "Soon" placeholder; they should
be removed from the sidebar when that mini-app reorder subsystem is pruned.

## Modes

- **FadMic** (microphone-only recording) is a placeholder mode. The Mic segment is
  hidden in the mode switcher; only Camera and Screen are exposed.

## Re-enabling a feature

Add the UI entry back only after the feature is implemented end to end. Keep the
Settings layout, the feature's fragment/activity, and the relevant strings in
sync, and remove the entry from this list.
