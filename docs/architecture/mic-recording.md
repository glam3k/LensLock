---
title: "Microphone Recording Mode"
description: "Audio-only recording architecture: Mic mode, fragmented AAC/MP4 service, storage, indexing and playback."
date: 2026-12-14
author: LensLock
category: Engineering
tags:
  - Android
  - Audio
  - AAC
  - Fragmented MP4
  - Recording
---

# Microphone Recording Mode

Mic mode is deliberately separate from the camera recording pipeline. It records an
AAC audio track to an MP4 container and does not use the camera, OpenGL, watermark or
streaming pipelines.

## Components

- `MicRecordingService` (`src/full`) — foreground audio recorder.
- `MicHomeFragment` (`src/full`) — timer, permission, start/pause/resume/stop.
- `AudioMp4Recorder` — AudioRecord/AAC/fragmented muxer capture loop.
- `MicQuality` — Voice/Standard/High presets.
- `MicRecordingState` — process-local active/mute guard.
- `fragment_mic_home.xml` — mic-mode home screen.
- `FullFeatures` — exposes the mic Home fragment; Lite gets `null`.
- `ModeSwitcherComponent` — enables the `Mic` segment in Full builds.
- `MainActivity` — adds the `0_fadmic` Home fragment tag and routing.
- `FastFileScanner` / `RecordsFragment` — index `LensLockRoot/Mic/` as `Category.MIC`.
- `RecordingStoragePaths.Category.MIC` — creates the Mic directory.

## Recording

- Output: `Android/data/<package>/files/<brand>/Mic/FadMic_yyyyMMdd_HHmmss.mp4`,
  or a `Mic/` child under the configured SAF tree.
- Pipeline: `AudioRecord` → AAC `MediaCodec` → fragmented MP4 muxer.
- The same file is finalized in place on stop; abandoned fMP4 files are repaired by the
  existing self-healing scan.
- Foreground service type: `microphone`.
- Actions: start, stop, pause, resume, query.
- State broadcast: `ACTION_MIC_RECORDING_STATE` with state and elapsed time.
- Completion uses the existing `ACTION_RECORDING_COMPLETE` broadcast so Records refreshes.
- The notification has pause/resume, mute/unmute and stop actions.
- Quality presets: Voice (64k mono), Standard (128k mono), High (192k stereo).

Pause stops reading from `AudioRecord` and resumes the same encoder/muxer timeline.
Elapsed time excludes paused periods. The UI derives the live timer from the last
broadcast and `elapsedRealtime()`.

## Storage and playback

Mic files are audio-only MP4s. They use the existing video index so they appear in
Records without a second database:

- `Category.MIC`
- `MediaType.AUDIO` (audio-only MP4; no video track)
- Duration is probed like other recordings.
- The list shows a mic icon instead of attempting a video thumbnail.
- `VideoPlayerActivity` plays the audio track and shows the waveform/controls.

The Mic chip in Records filters this category. Internal and SAF storage are both
supported; SAF files are written through a `ParcelFileDescriptor` and finalized through
the same muxer/finalization path.

## Microphone Routing Policy

Mic mode intentionally keeps routing simple:

- Default input source: Android's system-default microphone.
- Wired/USB selection: applied through the shared Audio Recording input-source setting
  and `AudioRecord.setPreferredDevice()`.
- Bluetooth headset microphones are not explicitly supported: no SCO/communication-mode
  negotiation is performed, so a BT mic may be ignored or fall back to the phone mic.
- No hot-swap handling: changing or removing the input device mid-recording can leave
  the active route unavailable. Restart recording after changing microphones.
- High-quality capture should use the phone mic, a wired headset mic, or a USB mic.

This is a deliberate scope decision, not a claim that Bluetooth recording works.

## Behaviour and Limits

- Hardware start/stop/toggle, mute, unmute and toggle-mute route to Mic mode when
  `FADMIC` is active.
- In-app and notification mute write zero PCM samples while keeping the AAC timeline
  continuous.
- Input source is selected in Settings → Audio Recording; the mic screen links to it.
- Bluetooth SCO/hot-swap is intentionally unsupported. Use phone, wired or USB mics and
  do not change input devices mid-recording.
- No duration limit yet.
- No waveform sidecar; playback derives the waveform.
- Mic recording is Full-flavor only.
