package com.fadcam.triggers;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import androidx.core.content.ContextCompat;

import com.fadcam.CameraType;
import com.fadcam.Constants;
import com.fadcam.FLog;
import com.fadcam.FeatureRegistry;
import com.fadcam.MainActivity;
import com.fadcam.PhotoCaptureActivity;
import com.fadcam.SharedPreferencesManager;
import com.fadcam.dualcam.service.DualCameraRecordingService;
import com.fadcam.mic.MicRecordingState;
import com.fadcam.service.FadRecScreenshotAccessibilityService;
import com.fadcam.services.RecordingService;
import com.fadcam.services.TorchService;
import com.fadcam.utils.ServiceUtils;

/**
 * Optional global hardware triggers. Only volume keys and screen-off events are
 * delivered by Android accessibility; the physical power key is system-reserved.
 *
 * Actions are dispatched directly to the recording/torch services as long as the
 * target is a service. Only actions that genuinely need a UI (opening the app,
 * screen-capture consent, or an idle still-photo capture whose CameraX session
 * needs an activity lifecycle) start an activity.
 */
public class HardwareTriggerService extends AccessibilityService {

    private static final String TAG = "HardwareTriggerService";
    private static final long DOUBLE_TAP_MS = 420L;
    private static final long BOTH_VOLUMES_MS = 240L;

    // Outcome of executing a mapped action. Stateful actions report the end
    // state so the configured haptic describes where the device ended up.
    private static final int OUTCOME_SILENT = -1;
    private static final int OUTCOME_OK = 0;
    private static final int OUTCOME_RECORDING = 1;
    private static final int OUTCOME_IDLE = 2;
    private static final int OUTCOME_CAMERA_BACK = 3;
    private static final int OUTCOME_CAMERA_FRONT = 4;
    private static final int OUTCOME_MUTED = 5;
    private static final int OUTCOME_UNMUTED = 6;

    private static final String SCREEN_RECORDING_SERVICE =
            "com.fadcam.fadrec.services.ScreenRecordingService";
    private static final String MIC_RECORDING_SERVICE =
            "com.fadcam.mic.services.MicRecordingService";
    private static final String SCREEN_PERMISSION_ACTIVITY =
            "com.fadcam.fadrec.ui.TransparentPermissionActivity";
    private static final String EXTRA_SCREEN_START_ON_GRANT =
            "com.fadcam.fadrec.EXTRA_START_RECORDING_ON_GRANT";

    private long lastVolumeDownTap = 0L;
    private long lastVolumeUpTap = 0L;

    public static boolean isServiceEnabled(Context context) {
        try {
            int enabled = Settings.Secure.getInt(context.getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED);
            if (enabled != 1) return false;
            String services = Settings.Secure.getString(context.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (services == null) return false;
            ComponentName component = new ComponentName(context, HardwareTriggerService.class);
            return services.contains(component.flattenToString());
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        try {
            AccessibilityServiceInfo info = getServiceInfo();
            if (info != null) {
                FLog.d(TAG, "service flags=" + info.flags + " capabilities=" + info.getCapabilities());
                info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
                setServiceInfo(info);
            }
        } catch (Exception e) {
            FLog.w(TAG, "Could not request key filtering", e);
        }
        FLog.d(TAG, "Global hardware triggers connected");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Key filtering does not require window events.
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        FLog.d(TAG, "onKeyEvent: " + (event == null ? "null" : event.getKeyCode() + " action=" + event.getAction()));
        if (event == null || event.getAction() != KeyEvent.ACTION_DOWN
                || event.getRepeatCount() > 0
                || !HardwareTriggerPrefs.isEnabled(this)) {
            return false;
        }
        // Optional gate: don't consume volume keys while the keyguard is locked.
        if (!HardwareTriggerPrefs.isAllowedWhileLocked(this) && isDeviceLocked()) {
            FLog.d(TAG, "Trigger ignored: device locked and Allow while locked is off");
            return false;
        }

        long now = SystemClock.uptimeMillis();
        if (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (now - lastVolumeUpTap <= BOTH_VOLUMES_MS
                    && hasAction(HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES)) {
                lastVolumeDownTap = 0;
                lastVolumeUpTap = 0;
                runMappedAction(HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES);
                return true;
            }
            if (now - lastVolumeDownTap <= DOUBLE_TAP_MS
                    && hasAction(HardwareTriggerPrefs.TRIGGER_VOLUME_DOWN)) {
                lastVolumeDownTap = 0;
                runMappedAction(HardwareTriggerPrefs.TRIGGER_VOLUME_DOWN);
                return true;
            }
            lastVolumeDownTap = now;
        } else if (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP) {
            if (now - lastVolumeDownTap <= BOTH_VOLUMES_MS
                    && hasAction(HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES)) {
                lastVolumeDownTap = 0;
                lastVolumeUpTap = 0;
                runMappedAction(HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES);
                return true;
            }
            if (now - lastVolumeUpTap <= DOUBLE_TAP_MS
                    && hasAction(HardwareTriggerPrefs.TRIGGER_VOLUME_UP)) {
                lastVolumeUpTap = 0;
                runMappedAction(HardwareTriggerPrefs.TRIGGER_VOLUME_UP);
                return true;
            }
            lastVolumeUpTap = now;
        }
        return false;
    }

    private boolean hasAction(String triggerKey) {
        return !HardwareTriggerPrefs.ACTION_NONE.equals(
                HardwareTriggerPrefs.getAction(this, triggerKey));
    }

    private void runMappedAction(String triggerKey) {
        if (!HardwareTriggerPrefs.isEnabled(this)) return;
        String action = HardwareTriggerPrefs.getAction(this, triggerKey);
        if (HardwareTriggerPrefs.ACTION_NONE.equals(action)) return;

        int outcome;
        try {
            outcome = performAction(action);
        } catch (Exception e) {
            outcome = OUTCOME_SILENT;
            FLog.w(TAG, "Hardware action failed: " + action, e);
        }
        FLog.d(TAG, "Trigger " + triggerKey + " -> " + action + " outcome=" + outcomeName(outcome));
        // End-state haptics: stateful actions report the resulting state even
        // when the request was a no-op (e.g. start while already recording).
        if (outcome != OUTCOME_SILENT) {
            String hapticKey = HardwareTriggerPrefs.slotKey(triggerKey, slotSuffixForOutcome(outcome));
            com.fadcam.haptics.HapticFeedbackPlayer.play(this,
                    HardwareTriggerPrefs.getHaptic(this, hapticKey),
                    HardwareTriggerPrefs.getHapticCount(this, hapticKey),
                    HardwareTriggerPrefs.getHapticDurationMs(this, hapticKey));
        }
    }

    private int performAction(String action) {
        switch (action) {
            case HardwareTriggerPrefs.ACTION_START_CAMERA_RECORDING:
                return startRecording(TARGET_CAMERA);
            case HardwareTriggerPrefs.ACTION_STOP_CAMERA_RECORDING:
                return stopRecording(TARGET_CAMERA);
            case HardwareTriggerPrefs.ACTION_TOGGLE_CAMERA_RECORDING:
                return toggleRecording(TARGET_CAMERA);
            case HardwareTriggerPrefs.ACTION_START_SCREEN_RECORDING:
                return startRecording(TARGET_SCREEN);
            case HardwareTriggerPrefs.ACTION_STOP_SCREEN_RECORDING:
                return stopRecording(TARGET_SCREEN);
            case HardwareTriggerPrefs.ACTION_TOGGLE_SCREEN_RECORDING:
                return toggleRecording(TARGET_SCREEN);
            case HardwareTriggerPrefs.ACTION_START_MIC_RECORDING:
                return startRecording(TARGET_MIC);
            case HardwareTriggerPrefs.ACTION_STOP_MIC_RECORDING:
                return stopRecording(TARGET_MIC);
            case HardwareTriggerPrefs.ACTION_TOGGLE_MIC_RECORDING:
                return toggleRecording(TARGET_MIC);
            case HardwareTriggerPrefs.ACTION_TAKE_PHOTO:
                return takePhoto();
            case HardwareTriggerPrefs.ACTION_SWITCH_CAMERA:
                return switchCamera();
            case HardwareTriggerPrefs.ACTION_TOGGLE_TORCH:
                return toggleTorch();
            case HardwareTriggerPrefs.ACTION_SCREENSHOT:
                return takeScreenshot();
            case HardwareTriggerPrefs.ACTION_OPEN_APP:
                launchApp();
                return OUTCOME_OK;
            case HardwareTriggerPrefs.ACTION_MUTE:
            case HardwareTriggerPrefs.ACTION_UNMUTE:
            case HardwareTriggerPrefs.ACTION_TOGGLE_MUTE:
                return applyMuteAction(action);
            default:
                return OUTCOME_SILENT;
        }
    }

    // ---------------------------------------------------------------------
    // Explicit recording controls (Camera / Screen / Mic)
    // ---------------------------------------------------------------------

    private static final int TARGET_CAMERA = 0;
    private static final int TARGET_SCREEN = 1;
    private static final int TARGET_MIC = 2;

    private boolean isMicRecordingActive() {
        return MicRecordingState.isActive();
    }

    private boolean isScreenRecordingActive() {
        return SharedPreferencesManager.getInstance(this).isScreenRecordingInProgress()
                && ServiceUtils.isServiceRunning(this, SCREEN_RECORDING_SERVICE);
    }

    private boolean isCameraRecordingActive() {
        return SharedPreferencesManager.getInstance(this).isRecordingInProgress();
    }

    private boolean isRecordingActiveForTarget(int target) {
        if (target == TARGET_MIC) return isMicRecordingActive();
        if (target == TARGET_SCREEN) return isScreenRecordingActive();
        return isCameraRecordingActive();
    }

    private boolean isAnyRecordingActive() {
        return isCameraRecordingActive() || isScreenRecordingActive() || isMicRecordingActive();
    }

    private boolean isAnyOtherRecordingActive(int target) {
        if (target != TARGET_CAMERA && isCameraRecordingActive()) return true;
        if (target != TARGET_SCREEN && isScreenRecordingActive()) return true;
        return target != TARGET_MIC && isMicRecordingActive();
    }

    private static String targetName(int target) {
        switch (target) {
            case TARGET_SCREEN: return "screen";
            case TARGET_MIC: return "mic";
            default: return "camera";
        }
    }

    /**
     * Start a specific recorder. Starting while any recording is already active
     * is a safe no-op (no restart, no stacked sessions) and reports the RECORDING
     * end state so the configured active pattern confirms something is recording.
     */
    private int startRecording(int target) {
        if (isRecordingActiveForTarget(target)) {
            FLog.d(TAG, "Start ignored: " + targetName(target) + " recording already active");
            return OUTCOME_RECORDING;
        }
        if (isAnyRecordingActive()) {
            FLog.d(TAG, "Start ignored: another recording is active");
            return OUTCOME_RECORDING;
        }
        if (target == TARGET_MIC) {
            return dispatchMic(Constants.INTENT_ACTION_START_MIC_RECORDING)
                    ? OUTCOME_RECORDING : OUTCOME_SILENT;
        }
        if (target == TARGET_SCREEN) {
            return launchScreenCaptureConsent();
        }
        // Camera (single or dual PiP)
        CameraType camera = SharedPreferencesManager.getInstance(this).getCameraSelection();
        Intent intent;
        if (camera != null && camera.isDual()) {
            intent = new Intent(this, DualCameraRecordingService.class);
            intent.setAction(Constants.INTENT_ACTION_START_DUAL_RECORDING);
        } else {
            intent = new Intent(this, RecordingService.class);
            intent.setAction(Constants.INTENT_ACTION_START_RECORDING);
        }
        ContextCompat.startForegroundService(this, intent);
        return OUTCOME_RECORDING;
    }

    /**
     * Stop a specific recorder. Stopping when that recorder is inactive is a
     * safe no-op; the resulting state (IDLE, or RECORDING when another recorder
     * is still active) still drives the end-state haptic.
     */
    private int stopRecording(int target) {
        if (!isRecordingActiveForTarget(target)) {
            FLog.d(TAG, "Stop ignored: " + targetName(target) + " recording is not active");
            return isAnyRecordingActive() ? OUTCOME_RECORDING : OUTCOME_IDLE;
        }
        boolean otherActive = isAnyOtherRecordingActive(target);
        if (target == TARGET_MIC) {
            if (!dispatchMic(Constants.INTENT_ACTION_STOP_MIC_RECORDING)) return OUTCOME_SILENT;
            return otherActive ? OUTCOME_RECORDING : OUTCOME_IDLE;
        }
        if (target == TARGET_SCREEN) {
            Intent stop = new Intent();
            stop.setComponent(new ComponentName(getPackageName(), SCREEN_RECORDING_SERVICE));
            stop.setAction(Constants.INTENT_ACTION_STOP_SCREEN_RECORDING);
            ContextCompat.startForegroundService(this, stop);
            return otherActive ? OUTCOME_RECORDING : OUTCOME_IDLE;
        }
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(this);
        boolean dual = ServiceUtils.isServiceRunning(this, DualCameraRecordingService.class)
                || (spm.getCameraSelection() != null && spm.getCameraSelection().isDual()
                    && spm.isRecordingInProgress());
        Intent stop = new Intent(this, dual ? DualCameraRecordingService.class : RecordingService.class);
        stop.setAction(dual
                ? Constants.INTENT_ACTION_STOP_DUAL_RECORDING
                : Constants.INTENT_ACTION_STOP_RECORDING);
        ContextCompat.startForegroundService(this, stop);
        return otherActive ? OUTCOME_RECORDING : OUTCOME_IDLE;
    }

    private int toggleRecording(int target) {
        if (isRecordingActiveForTarget(target)) {
            return stopRecording(target);
        }
        if (isAnyRecordingActive()) {
            FLog.d(TAG, "Toggle ignored: another recording is active");
            return OUTCOME_RECORDING;
        }
        return startRecording(target);
    }

    private boolean dispatchMic(String action) {
        Intent intent = new Intent(action);
        intent.setComponent(new ComponentName(getPackageName(), MIC_RECORDING_SERVICE));
        try {
            ContextCompat.startForegroundService(this, intent);
            return true;
        } catch (Exception e) {
            FLog.w(TAG, "Mic hardware trigger failed: " + action, e);
            return false;
        }
    }

    /**
     * Screen capture needs Android's MediaProjection consent dialog, so it cannot
     * be started fully silently. Run the transparent consent activity in its own
     * task so an existing LensLock task is not pulled to the foreground.
     */
    private int launchScreenCaptureConsent() {
        try {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(getPackageName(), SCREEN_PERMISSION_ACTIVITY));
            intent.putExtra(EXTRA_SCREEN_START_ON_GRANT, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            startActivity(intent);
            // The dialog owns the outcome; stay silent until recording truly starts.
            return OUTCOME_SILENT;
        } catch (Exception e) {
            FLog.w(TAG, "Screen capture consent activity unavailable", e);
            return OUTCOME_SILENT;
        }
    }

    // ---------------------------------------------------------------------
    // Other actions
    // ---------------------------------------------------------------------

    private int switchCamera() {
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(this);
        CameraType current = spm.getCameraSelection();

        if (current != null && current.isDual()) {
            // Dual mode streams both cameras at once; there is no "other" camera.
            FLog.w(TAG, "Camera switch ignored: Dual mode cannot switch");
            return OUTCOME_SILENT;
        }

        CameraType target = (current == CameraType.FRONT) ? CameraType.BACK : CameraType.FRONT;

        if (spm.isRecordingInProgress()) {
            FLog.i(TAG, "Recording active, switching live " + current + " -> " + target);
            Intent switchIntent = new Intent(this, RecordingService.class);
            switchIntent.setAction(Constants.INTENT_ACTION_SWITCH_CAMERA);
            switchIntent.putExtra(Constants.INTENT_EXTRA_CAMERA_TYPE_SWITCH, target.name());
            ContextCompat.startForegroundService(this, switchIntent);
        } else {
            FLog.i(TAG, "Idle, persisting camera selection " + current + " -> " + target);
            spm.sharedPreferences.edit()
                    .putString(Constants.PREF_CAMERA_SELECTION, target.name())
                    .apply();
        }
        return target == CameraType.FRONT ? OUTCOME_CAMERA_FRONT : OUTCOME_CAMERA_BACK;
    }

    private int toggleTorch() {
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(this);
        Intent intent;
        if (FeatureRegistry.streaming().isStreamingEnabled()) {
            boolean dualRunning = ServiceUtils.isServiceRunning(this, DualCameraRecordingService.class)
                    || (spm.getCameraSelection() != null && spm.getCameraSelection().isDual());
            intent = new Intent(this, dualRunning ? DualCameraRecordingService.class : RecordingService.class);
            intent.setAction(Constants.INTENT_ACTION_TOGGLE_RECORDING_TORCH);
        } else {
            intent = new Intent(this, TorchService.class);
            intent.setAction(Constants.INTENT_ACTION_TOGGLE_TORCH);
        }
        ContextCompat.startForegroundService(this, intent);
        return OUTCOME_OK;
    }

    private int takePhoto() {
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(this);
        if (spm.isRecordingInProgress()) {
            boolean dual = spm.getCameraSelection() != null && spm.getCameraSelection().isDual();
            Intent capture = new Intent(this, dual ? DualCameraRecordingService.class : RecordingService.class);
            capture.setAction(Constants.INTENT_ACTION_CAPTURE_PHOTO);
            ContextCompat.startForegroundService(this, capture);
            return OUTCOME_OK;
        }
        // Idle still capture uses a CameraX session, which needs an activity
        // lifecycle. Run the tiny translucent activity in its own task so an
        // existing LensLock task is not brought to the foreground.
        Intent photo = new Intent(this, PhotoCaptureActivity.class);
        photo.setAction(Intent.ACTION_VIEW);
        photo.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        startActivity(photo);
        return OUTCOME_OK;
    }

    private int takeScreenshot() {
        if (!FadRecScreenshotAccessibilityService.isServiceEnabled(this)) {
            FLog.w(TAG, "Screenshot trigger ignored: screenshot access is off");
            return OUTCOME_SILENT;
        }
        Intent shot = new Intent(Constants.ACTION_TRIGGER_FADREC_SCREENSHOT);
        shot.setPackage(getPackageName());
        sendBroadcast(shot);
        return OUTCOME_OK;
    }

    private void launchApp() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    // ---------------------------------------------------------------------
    // Mute controls
    // ---------------------------------------------------------------------

    /**
     * Mute actions target the active recorder (Mic, Screen, Camera priority),
     * or the app's selected recording mode when idle. They are never tied to a
     * hard-coded mode.
     */
    private int resolveMuteTarget() {
        if (isMicRecordingActive()) return TARGET_MIC;
        if (isScreenRecordingActive()) return TARGET_SCREEN;
        if (isCameraRecordingActive()) return TARGET_CAMERA;
        String mode = SharedPreferencesManager.getInstance(this).getCurrentRecordingMode();
        if (Constants.MODE_FADMIC.equals(mode)) return TARGET_MIC;
        if (Constants.MODE_FADREC.equals(mode)) return TARGET_SCREEN;
        return TARGET_CAMERA;
    }

    private boolean isMutedForTarget(int target) {
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(this);
        if (target == TARGET_MIC) return MicRecordingState.isMuted();
        if (target == TARGET_SCREEN) return spm.isScreenRecordingMuted();
        return spm.isAudioMuted();
    }

    private int applyMuteAction(String action) {
        int target = resolveMuteTarget();
        boolean muted = isMutedForTarget(target);
        boolean desired;
        switch (action) {
            case HardwareTriggerPrefs.ACTION_MUTE:
                if (muted) return OUTCOME_MUTED;
                desired = true;
                break;
            case HardwareTriggerPrefs.ACTION_UNMUTE:
                if (!muted) return OUTCOME_UNMUTED;
                desired = false;
                break;
            case HardwareTriggerPrefs.ACTION_TOGGLE_MUTE:
                desired = !muted;
                break;
            default:
                return OUTCOME_SILENT;
        }
        if (!applyMuted(target, desired)) return OUTCOME_SILENT;
        return desired ? OUTCOME_MUTED : OUTCOME_UNMUTED;
    }

    private boolean applyMuted(int target, boolean muted) {
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(this);
        try {
            if (target == TARGET_MIC) {
                MicRecordingState.setMuted(muted);
                if (isMicRecordingActive()) {
                    Intent intent = new Intent(Constants.INTENT_ACTION_SET_MIC_MUTED);
                    intent.setComponent(new ComponentName(getPackageName(), MIC_RECORDING_SERVICE));
                    intent.putExtra(Constants.EXTRA_MIC_MUTED, muted);
                    ContextCompat.startForegroundService(this, intent);
                }
                return true;
            }
            if (target == TARGET_SCREEN) {
                spm.setScreenRecordingMuted(muted);
                if (isScreenRecordingActive()) {
                    Intent intent = new Intent(Constants.INTENT_ACTION_SET_SCREEN_RECORDING_MUTE);
                    intent.setComponent(new ComponentName(getPackageName(), SCREEN_RECORDING_SERVICE));
                    intent.putExtra(Constants.EXTRA_SCREEN_RECORDING_MUTED, muted);
                    ContextCompat.startForegroundService(this, intent);
                }
                return true;
            }
            spm.setAudioMuted(muted);
            if (isCameraRecordingActive()) {
                Intent intent = new Intent(this, RecordingService.class);
                intent.setAction(Constants.INTENT_ACTION_SET_AUDIO_MUTED);
                intent.putExtra(Constants.EXTRA_AUDIO_MUTED, muted);
                ContextCompat.startForegroundService(this, intent);
            }
            return true;
        } catch (Exception e) {
            FLog.w(TAG, "Mute dispatch failed", e);
            return false;
        }
    }

    private boolean isDeviceLocked() {
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            return km != null && km.isDeviceLocked();
        } catch (Exception e) {
            return false;
        }
    }

    // ---------------------------------------------------------------------
    // Haptic outcome mapping
    // ---------------------------------------------------------------------

    private static String slotSuffixForOutcome(int outcome) {
        switch (outcome) {
            case OUTCOME_RECORDING: return HardwareTriggerPrefs.SLOT_RECORDING;
            case OUTCOME_IDLE: return HardwareTriggerPrefs.SLOT_IDLE;
            case OUTCOME_CAMERA_BACK: return HardwareTriggerPrefs.SLOT_CAMERA_BACK;
            case OUTCOME_CAMERA_FRONT: return HardwareTriggerPrefs.SLOT_CAMERA_FRONT;
            case OUTCOME_MUTED: return HardwareTriggerPrefs.SLOT_MUTED;
            case OUTCOME_UNMUTED: return HardwareTriggerPrefs.SLOT_UNMUTED;
            default: return HardwareTriggerPrefs.SLOT_GENERIC;
        }
    }

    private static String outcomeName(int outcome) {
        switch (outcome) {
            case OUTCOME_OK: return "OK";
            case OUTCOME_RECORDING: return "RECORDING";
            case OUTCOME_IDLE: return "IDLE";
            case OUTCOME_CAMERA_BACK: return "CAMERA_BACK";
            case OUTCOME_CAMERA_FRONT: return "CAMERA_FRONT";
            case OUTCOME_MUTED: return "MUTED";
            case OUTCOME_UNMUTED: return "UNMUTED";
            default: return "SILENT";
        }
    }

}
