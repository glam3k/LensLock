# LensLock

LensLock is a private fork of [FadCam](https://github.com/anonfaded/FadCam) — a
privacy-focused Android camera and screen recorder — stripped down to a focused,
core recording app with optional root-powered hardware triggers.

Licensed under **GPL-3.0**. Upstream copyright and license notices are retained;
the name, logo and product surface are LensLock's.

---

## Build variants

| Flavor | Contents | Build |
|--------|----------|-------|
| `default` | Camera recording only. No screen recording, motion, forensics, editor, or downloadable engines. Downloadable-assets UI is hidden. | `./gradlew assembleDefaultDebug` |
| `full` | Camera + screen recording (FadRec), motion detection, digital forensics, Faditor, dual camera, downloadable engines/models. | `./gradlew assembleFullDebug` |

Debug builds install as `com.lenslock.beta`. Release installs as `com.lenslock`.
(The Java namespace stays `com.fadcam`; the applicationId is LensLock-owned, so it no
longer collides with upstream FadCam.)

---

## What LensLock removed from upstream

**Monetization / promotion**
- "Get Pro" button, Pro screen, weekly Pro reminders, Patreon/donation UI.
- What's New screen, update checking (GitHub release feed), iOS/Lite cross-promo.
- Review / report-bug / follow-on-X / Discord / community / tutorials / README cards.

**Branding**
- Eyeball avatar mascot and its toggle switches (now standard switches).
- FadCam wordmark, banner, launcher aliases, alternate icon grid, design-assets.
- FadCam/FadSec strings across English and all 12 translations.
- Teal accent → LensLock lens/keyhole mark; app icon and adaptive/monochrome icon.

**Features intentionally not shipped**
See [`docs/features/deferred-features.md`](docs/features/deferred-features.md):
Thermal Guardian, Audio Vision, Scheduled Recording, Profiles, FadMic, and the
unbuilt mini apps (only Torch and QR Scanner ship).

---

## Root capabilities

- `MagiskRootManager` / `RootManager` — `su -c` execution with `su` path detection.
- `VolumeDoubleTapService` (Kotlin) — accessibility service for double-tap volume
  triggers. The module now applies the Kotlin plugin.
- Trigger actions map to recording start/stop/camera switch intents.

Root features are scaffolded; they are not wired into the main UI yet.

---

## Storage

Recordings use `Downloads/LensLock` (and `LensLock/` under the app-private tree),
so they no longer mix with upstream FadCam files.

---

## Docs

- Feature/architecture docs: [`docs/home.md`](docs/home.md)
- Deferred features and how to re-enable them:
  [`docs/features/deferred-features.md`](docs/features/deferred-features.md)

---

## Notes

- No Google Play / F-Droid listing; update checking is removed.
- No analytics, ads, trackers, or crash reporting.
- The Android package name (`com.fadcam`) and storage folder (`FadCam`) are
  internal and intentionally unchanged.
