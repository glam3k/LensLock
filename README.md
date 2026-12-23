# LensLock

A private, privacy-first Android camera and screen recorder, forked from
[FadCam](https://github.com/anonfaded/FadCam) and stripped to a focused core app.

No ads, no trackers, no analytics, no crash reporting. Licensed under
**GPL-3.0**; upstream copyright and license notices are retained.

---

## Features

### Core (default flavor)
- Camera video recording (front/back), photos, and screen-shortcut capture.
- Crash-safe Hybrid MP4 pipeline — recordings stay playable through crashes.
- Watermark, storage location, theme and notification settings.
- QR Scanner mini app.
- Tab lock / privacy features.

### Full flavor additions
- Screen recording (FadRec) with annotation tools.
- Motion detection and digital forensics.
- Faditor video editor and dual-camera recording.
- Downloadable engines/models (OpenCV, ffmpeg-kit, RF-DETR) via the asset manager.

### Triggers
- Optional global volume-button shortcuts and opt-in external trigger broadcasts (Key Mapper, Tasker, adb), with per-outcome haptics and a recording reminder pulse.
- LensLock itself needs no root — see [docs/architecture/hardware-triggers.md](docs/architecture/hardware-triggers.md).

---

## Build

```bash
# Camera only (stripped)
./gradlew assembleDefaultDebug

# Camera + screen recording, motion, forensics, editor
./gradlew assembleFullDebug
```

| Flavor | Debug package | Release package |
|--------|---------------|-----------------|
| `default` | `com.lenslock.beta` | `com.lenslock` |
| `full` | `com.lenslock.beta` | `com.lenslock` |

Both flavors share the `com.fadcam` namespace. Debug builds are signed with the
release key so they can update in place.

### Signing

`local.properties` must define `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`
and `KEY_PASSWORD`. A debug keystore is included for local builds.

---

## Storage

Recordings use `Downloads/FadCam` (and the app-private `FadCam/` tree for
crash-safe in-progress files). The folder name is intentionally unchanged so
existing recordings keep resolving.

---

## Documentation

- [Project changes / current state](LENSLOCK_CHANGES.md)
- [Docs index](docs/home.md)
- [Deferred features](docs/features/deferred-features.md)
- [Changelog](CHANGELOG.md)

---

## License

GPL-3.0. See [LICENSE](LICENSE). LensLock is an independent fork; FadCam is the
upstream project by anonfaded / FadSec Lab.
