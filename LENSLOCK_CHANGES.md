# LensLock - Fork of FadCam with Root Capabilities

## Overview
LensLock is a private fork of [FadCam](https://github.com/anonfaded/FadCam) — a privacy-focused Android camera/screen recording app — enhanced with **root capabilities** for rooted devices (Magisk).

**Upstream:** `anonfaded/FadCam` → **Fork:** `glam3k/LensLock` (private)

---

## What is LensLock?

LensLock is a camera app for rooted phones (Magisk) that adds:
- **Root command execution** via `su -c`
- **Hardware trigger support** — double-tap volume keys to start/stop recording, switch cameras
- **Lockscreen recording** — start recording from lockscreen via volume keys
- **Root-powered camera controls** — force resolution, enable HAL3, keep screen on during recording

---

## Architecture

```
LensLock (com.fadcam)
├── FadCam Core (Camera2 + OpenGL + Media3 + FFmpeg)
│   ├── RecordingService          # Crash-safe MP4 pipeline
│   ├── DualCameraRecordingService  # PiP dual-camera
│   ├── RecordingTileService       # QS tile
│   └── RecordingStart/Stop/Toggle
│
├── FadRec (Screen Recording) — RESTORED
│   ├── ScreenRecordingService      # MediaProjection screen recording
│   ├── ScreenRecordingTileService  # QS tile
│   ├── FloatingControlsService     # Overlay controls
│   ├── AnnotationService           # On-screen drawing
│   ├── TransparentPermissionActivity  # MediaProjection permission
│   ├── FloatingControlsService
│   ├── AnnotationService
│   ├── ColorPickerDialogActivity
│   ├── ProjectNamingDialogActivity
│   ├── ProjectSelectionDialogActivity
│   └── ScreenRecordingTileService
│
├── Root Capabilities (NEW)
│   ├── MagiskRootManager          # su -c execution
│   ├── RootManager                 # Abstract interface
│   ├── VolumeDoubleTapService     # AccessibilityService for hardware triggers
│   ├── CameraSettingsRepository   # Persistent trigger/action config
│   └── NotificationHelper
│
└── Root Triggers (Hardware)
    ├── Volume Down ×2  → Start recording
    ├── Volume Up ×2    → Stop recording  
    └── Both Volumes    → Switch camera
```

---

## Repositories

| Repo | Purpose |
|------|---------|
| `glam3k/RootAppTemplate` | Clean template (minimal hello-world) |
| `glam3k/LensLock` | **Main repo** — FadCam fork + root + screen recording |

**GitHub:** `https://github.com/glam3k/LensLock` (private)

---

## Key Changes from Upstream FadCam

### Removed (Documented in `LENSLOCK_CHANGES.md`)
| Category | Removed | Reason |
|----------|---------|--------|
| Bluetooth/Wear/TV | Permissions, activities, services | Not needed for camera app |
| FadRec Screen Recording | ✅ **RESTORED** | Core feature |
| Faditor Video Editor | FaditorEditorActivity, ExportService, Transformer | Can re-add later |
| Text Editor | TextEditorActivity (FadRec overlay) | Not needed |
| Torch/Alarm/Media | TorchService, AlarmService, MediaButtonReceiver | Can re-add if needed |
| 15+ Icon Aliases | Reduced to 3 (Default, Faded, Camera) | Simplified |
| Wear/TV/Leanback | WatchMainActivity, TV launcher, Leanback | Not needed |
| Faditor Video Editor | EditorActivity, ExportService, Transformer | Can re-add later |
| 15+ Icon Aliases | Kept only 3 (Default, Faded, Camera) | Simplified |

### Restored (Critical)
- ✅ **Screen Recording (FadRec)** — All services, activities, tile services
- ✅ TransparentPermissionActivity (MediaProjection permission flow)
- ✅ ScreenRecordingService, ScreenRecordingTileService
- ✅ FloatingControlsService, AnnotationService
- ✅ ColorPickerDialog, ProjectNamingDialog, ProjectSelectionDialog
- ✅ ScreenRecordingTileService (QS tile)

---

## Build System

```bash
# Build default flavor (camera only)
./gradlew assembleDefaultDebug

# Build full flavor (includes FadRec, dual-cam, Faditor)
./gradlew assembleFullDebug

# Clean build
./gradlew clean assembleFullDebug --no-daemon
```

### Build Variants
| Flavor | Description |
|--------|-------------|
| `default` | Camera only (no screen rec, no dual-cam) |
| `full` | Full feature set (FadRec, dual-cam, Faditor) |

---

## Root Capabilities

### MagiskRootManager
```kotlin
val rootManager = MagiskRootManager.getInstance(context)
val result = rootManager.executeCommand("settings put system screen_off_timeout 0")
val hasRoot = rootManager.isRootAvailable()
val suPath = rootManager.getSuPath()  // Auto-detects /system/bin/su, /system/xbin/su, /magisk/bin/su, etc.
```

### VolumeDoubleTapService (AccessibilityService)
- **Volume Down ×2** → Start recording
- **Volume Up ×2** → Stop recording  
- **Both Volumes** → Switch camera
- Works when app is **closed/backgrounded** (AccessibilityService runs as system service)

### Root Commands Available
```bash
# Keep screen on during recording
su -c "settings put system screen_off_timeout 0"

# Enable Camera HAL3
su -c "setprop debug.camera.hal3.enabled 1"

# Force resolution
su -c "wm size 1920x1080"

# Start/stop recording via intents
am start -n com.fadcam/com.fadcam.RecordingStartActivity
am start -n com.fadcam/com.fadcam.RecordingStopActivity
am start -n com.fadcam/com.fadcam.CameraSwitchActivity
```

---

## Build Instructions

```bash
# Clone
git clone https://github.com/glam3k/LensLock.git
cd LensLock

# Setup local.properties (debug keystore + SDK path)
cat > local.properties << 'EOF'
sdk.dir=/path/to/android/sdk
KEYSTORE_FILE=/path/to/debug.keystore
KEYSTORE_PASSWORD=android
KEY_ALIAS=androiddebugkey
KEY_PASSWORD=android
EOF

# Generate debug keystore (once)
keytool -genkey -v -keystore debug.keystore -alias androiddebugkey \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass android -keypass android \
  -dname "CN=Android Debug,O=Android,C=US"

# Build
./gradlew assembleDefaultDebug   # Camera only
./gradlew assembleFullDebug      # Full features (FadRec, dual-cam)

# Install
adb install -r app/build/outputs/apk/full/debug/app-full-universal-debug.apk
```

### Enable Volume Double-Tap (Physical Device Only)
```bash
# Enable AccessibilityService
adb shell settings put secure enabled_accessibility_services \
  com.fadcam.beta/com.fadcam.triggers.VolumeDoubleTapService
```

---

## Project Structure

```
LensLock/
├── app/
│   ├── build.gradle.kts          # Build config (full + default flavors)
│   ├── proguard-rules.pro         # ProGuard rules (keeps FadRec classes)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml    # Manifest (all services/activities)
│       │   ├── java/com/fadcam/
│       │   │   ├── root/              # RootManager, MagiskRootManager
│       │   │   ├── triggers/          # VolumeDoubleTapService
│       │   │   ├── camera/            # CameraSettingsRepository
│       │   │   ├── fadrec/            # FadRec screen recording
│       │   │   │   ├── services/      # ScreenRecordingService, TileService
│       │   │   │   ├── ui/            # TransparentPermissionActivity, dialogs
│       │   │   │   ├── services/      # ScreenRecordingService, TileService
│       │   │   │   └── ui/            # FloatingControls, Annotation, dialogs
│       │   │   ├── root/              # RootManager, MagiskRootManager
│       │   │   ├── triggers/          # VolumeDoubleTapService
│       │   │   ├── camera/            # CameraSettingsRepository
│       │   │   ├── utils/             # NotificationHelper
│       │   │   └── receivers/         # TestReceiver
│       │   └── res/
│       └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── local.properties              # Local SDK/keystore paths
├── settings.gradle.kts
├── gradle.properties
├── LENSLOCK_CHANGES.md          # This file
└── README.md                     # Original FadCam README
```

---

## Known Issues / TODO

| Issue | Status |
|-------|--------|
| `ScreenRecordingService` missing from APK | ✅ **Fixed** — was never R8; the `full` source set simply wasn't compiled in the stale build, and `default` lacked the Lite-style manifest exclusions |
| ProGuard rules for FadRec classes added | ✅ Done (redundant — `-keep class * extends android.app.Service` already covers them) |
| Test on physical device (emulator can't test volume keys) | ⏳ Pending |
| Lockscreen recording via volume keys | ⏳ Pending |
| Custom icons (replace FadCam icons) | ⏳ Pending |

---

## Repos

| Repo | URL | Purpose |
|------|-----|---------|
| `glam3k/RootAppTemplate` | https://github.com/glam3k/RootAppTemplate | Clean template |
| `glam3k/LensLock` | https://github.com/glam3k/LensLock | **Main repo (private)** |

---

## Build Commands Reference

```bash
# Clean build
./gradlew clean assembleDefaultDebug --no-daemon   # Camera only
./gradlew clean assembleFullDebug --no-daemon     # Full (FadRec + dual-cam)

# Install
adb install -r app/build/outputs/apk/full/debug/app-full-universal-debug.apk
adb install -r app/build/outputs/apk/default/debug/app-default-universal-debug.apk

# Enable accessibility service (volume double-tap)
adb shell settings put secure enabled_accessibility_services \
  com.fadcam.beta/com.fadcam.triggers.VolumeDoubleTapService

# Grant permissions
adb shell pm grant com.fadcam.beta android.permission.CAMERA
adb shell pm grant com.fadcam.beta android.permission.RECORD_AUDIO
adb shell pm grant com.fadcam.beta android.permission.POST_NOTIFICATIONS
```

---

## Git History (Key Commits)

```bash
# Key commits in LensLock
4ad37727  Rebrand complete: FadCam -> LensLock, FadRec restored, root added
d0bdac8f  Add app icon switcher (activity aliases)
8e5f8c8e  Rebrand FadCam -> LensLock, simplify manifest, add root
74864846  Clean starter: remove test/debug code
73804ba3  Refactor nav shell and unify watermark rendering
```

---

## Flavor / Manifest Model (resolved)

LensLock keeps upstream FadCam's shared `src/main/AndroidManifest.xml`, which declares the
**full** component set. The two flavors split the code:

| Flavor | Code | Manifest |
|--------|------|----------|
| `default` (stripped) | `src/main/java` only | `src/default/AndroidManifest.xml` removes every Full-only component (FadRec, streaming, alarm, mini apps) and the MediaProjection/special-use permissions |
| `full` (everything) | `src/main/java` + `src/full/java` | shared main manifest, all components kept |

Full-only dependencies (LiteRT, OpenCV, ffmpeg-kit) are scoped to `fullImplementation`
only, so the stripped build stays small (`~16 MB` release vs `~34 MB` full release).

**Why it looked like R8 was stripping `ScreenRecordingService`:**
- `debug` has no `isMinifyEnabled`, so R8 never runs on debug builds at all.
- The keep rule was never the problem; `-keep public class * extends android.app.Service`
  already retains every service.
- The stale `build/intermediates/javac/fullDebug` output contained 0 `fadrec` classes —
  the `src/full/java` source set hadn't been compiled / was from an old partial build.
  A clean `assembleFullDebug` includes `ScreenRecordingService` in the dex.
- The `default` flavor used to declare FadRec in the shared manifest without compiling it;
  that mismatch is what produced the "missing class" symptom on stripped builds.

---

## License

GPL-3.0 (same as upstream FadCam)

---

*Last updated: 2025-12-12*