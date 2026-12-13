# LensLock changelog

## 4.5.0 — initial LensLock build

LensLock is a stripped-down fork of FadCam focused on private camera and screen
recording. This build rebrands the app and removes the upstream monetization,
community and placeholder surfaces.

### Branding
- New LensLock name and lens/keyhole launcher icon (adaptive, monochrome, legacy
  densities), header logo, watermark mark and notification icon.
- The eyeball avatar mascot is gone; every toggle is a standard switch, and the
  splash/Home/onboarding avatar slots use the LensLock mark.
- FadCam/FadSec strings rebranded across English and all 12 translations.
- Launcher alias icons and the shortcut icon grid removed — one app icon only.

### Removed
- Pro upsell, Pro reminders, Patreon/donations, What's New, and update checking.
- Review / report-bug / follow-on-X / Discord / community / tutorials / README
  cards and the sidebar usage card.
- Profiles, every unshipped mini app (Torch and QR Scanner remain), and the Mic
  mode tab.
- Thermal Guardian, Audio Vision and Scheduled Recording placeholders.
- Design-assets, FadCamPro/QRCodes/changelog imagery, dead Pro artwork and the
  unused upstream flavor source sets.

### Behaviour
- **default** flavor: camera recording only.
- **full** flavor: adds screen recording (FadRec), motion detection, digital
  forensics, Faditor and downloadable engines/models.
- Recordings still live under `Downloads/FadCam` so existing files keep
  resolving; the Android package remains `com.fadcam`.
- No ads, analytics, trackers or crash reporting. GPL-3.0; upstream copyright and
  license notices are retained.

### Known gaps
- Root trigger scaffolding (MagiskRootManager, VolumeDoubleTapService) is wired
  but not surfaced in the main UI yet.
- Deferred features are tracked in `docs/features/deferred-features.md`.
