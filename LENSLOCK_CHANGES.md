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
| `default` | Camera recording only. No screen/mic recording, motion, forensics, editor, or downloadable engines. Downloadable-assets UI is hidden. | `./gradlew assembleDefaultDebug` |
| `full` | Camera + screen recording (FadRec) + microphone mode (FadMic), motion detection, digital forensics, Faditor, dual camera, downloadable engines/models. | `./gradlew assembleFullDebug` |

Root debug builds install as `com.lenslock.root.beta`. Release installs as `com.lenslock.root`.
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
Thermal Guardian, Audio Vision, Scheduled Recording, Profiles, and the unbuilt mini
apps (only QR Scanner ships). Microphone mode is implemented in the full
flavor.

---

## Root capabilities

- `RootManager` — `su -c` execution with `su` path detection.
- `HardwareTriggerService` — accessibility volume/screen-off triggers with mappings
  for recording, camera, torch, screenshot, lock, mute and open-app.
- Root setup under Settings → Advanced → Hardware Triggers grants setup permissions
  and enables the accessibility services.
- Start/stop/toggle and mute routing follows the active Camera, Screen or Mic mode.

Root features remain opt-in; the default app behavior is unchanged when root is absent.

---

## Storage

Recordings use the app-private tree (`Android/data/<package>/files/LensLockRoot/`)
or a user-selected SAF tree. There is no public `Downloads/LensLock` default.

---

## Docs

- Feature/architecture docs: [`docs/home.md`](docs/home.md)
- Deferred features and how to re-enable them:
  [`docs/features/deferred-features.md`](docs/features/deferred-features.md)

---

## Notes

- No Google Play / F-Droid listing; update checking is removed.
- No analytics, ads, trackers, or crash reporting.
- The Java namespace (`com.fadcam`) is internal and intentionally unchanged; the
  storage folder and application ID are LensLock-owned.
