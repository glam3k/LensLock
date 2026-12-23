# LensLock Docs

Central hub for LensLock documentation, guides and development resources.

> **Flavor note:** these docs describe the **full** flavor. The stripped
> **default** flavor ships camera recording only — no screen recording, microphone mode,
> motion, forensics, Faditor, streaming or downloadable assets. See
> [`../LENSLOCK_CHANGES.md`](../LENSLOCK_CHANGES.md).

## Table of Contents

### Setup & Development
- [Setup Media3 Patched](development/setup/media3-patched.md) — **Essential**: setting up the patched Media3 library (required for compilation).
- [Fastlane Limits](development/fastlane/limits.md) — Metadata character limits for app store submissions.
- [Releasing](development/releasing.md) — Versions, tags, the beta flow and signing for LensLock and LensLock.
- [Logging](development/debugging/logging.md) — How LensLock logs and how to use FLog.

### Features & Internals
- [Feature Badge System](features/feature-badge-system.md) — How the in-app "NEW" badges work.
- [Motion Detection](features/motion-detection.md) — Automatic recording that starts when the scene moves.
- [Deferred Features](features/deferred-features.md) — Upstream features intentionally not shipped yet, and how to re-enable them.
- [Downloadable Assets](features/downloadable-assets.md) — Engines and models downloaded on demand, and why they are not in the APK.
- [Digital Forensics](features/digital-forensics.md) — Events, evidence snapshots and the live detection overlay.
- [On-device AI and Machine Learning](ai/on-device-models.md) — The RF-DETR detector: what it recognises, how it is run, lifecycle, cost and tuning.
- [Animation Components](architecture/animations.md) — Canvas scenes, the shared clock, and reuse rules.

### Video Recording
- [Triggers](architecture/hardware-triggers.md) — Volume-key shortcuts, external broadcast triggers (Key Mapper/Tasker), end-state haptics and the recording reminder pulse.
- [Dual Camera](architecture/dual-camera.md) — Overview of the dual camera recording system.
- [Hybrid MP4](architecture/hybrid-mp4.md) — The crash-safe Hybrid MP4 recording pipeline.
- [Microphone Recording](architecture/mic-recording.md) — Audio-only mode, fragmented AAC/MP4 capture, storage and playback.
- [Media Index and Filesystem Consistency](architecture/media-index.md) — Recording storage, the Room index, reconciliation, and safe external file automation.

### Streaming
- [Standard Streaming Publisher (planned)](architecture/rtmp-publisher.md) — RTMP push to a self-hosted MediaMTX server, replacing the removed cloud relay.
- [Streaming](architecture/streaming.md) — Overview of the streaming system.
- [Streaming Testing](streaming/testing.md) — How to test streaming features.
- [Cloud Streaming Usage and Limits](streaming/cloud-usage-and-limits.md) — Cloud upload, playback and limit requirements.

### Faditor Mini
- [Faditor Mini](architecture/faditor-mini.md) — High-level architecture of the Faditor Mini video editor.

## Contributing
- Docs are a work in progress. Feel free to suggest additions or improvements via issues/PRs.
- For code contributions, see the main repo README.
