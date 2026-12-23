package com.fadcam.triggers;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.fadcam.CameraType;
import com.fadcam.Constants;
import com.fadcam.FLog;
import com.fadcam.MainActivity;
import com.fadcam.PhotoCaptureActivity;
import com.fadcam.SharedPreferencesManager;
import com.fadcam.dualcam.service.DualCameraRecordingService;
import com.fadcam.haptics.HapticFeedbackPlayer;
import com.fadcam.mic.MicRecordingState;
import com.fadcam.service.FadRecScreenshotAccessibilityService;
import com.fadcam.services.RecordingService;
import com.fadcam.utils.ServiceUtils;

/**
 * Shared implementation of every hardware-trigger action. Used by the
 * accessibility trigger service and the exported external broadcast receiver so
 * both entry points have identical safe-no-op, mode, outcome and haptic rules.
 */
public final class TriggerActionExecutor {

    private static final String TAG = "TriggerActionExecutor";

    // Outcome of executing a mapped action. Stateful actions report the end
    // state so configured haptics describe where the device ended up.
    static final int OUTCOME_SILENT = -1;
    static final int OUTCOME_OK = 0;
    static final int OUTCOME_RECORDING = 1;
    static final int OUTCOME_IDLE = 2;
    static final int OUTCOME_CAMERA_BACK = 3;
    static final int OUTCOME_CAMERA_FRONT = 4;
    static final int OUTCOME_MUTED = 5;
    static final int OUTCOME_UNMUTED = 6;

    private static final String SCREEN_RECORDING_SERVICE =
            "com.fadcam.fadrec.services.ScreenRecordingService";
    private static final String MIC_RECORDING_SERVICE =
            "com.fadcam.mic.services.MicRecordingService";
    private static final String SCREEN_PERMISSION_ACTIVITY =
            "com.fadcam.fadrec.ui.TransparentPermissionActivity";
    private static final String EXTRA_SCREEN_START_ON_GRANT =
            "com.fadcam.fadrec.EXTRA_START_RECORDING_ON_GRANT";

    private static final int TARGET_CAMERA = 0;
    private static final int TARGET_SCREEN = 1;
    private static final int TARGET_MIC = 2;

    private final Context context;

    public TriggerActionExecutor(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Executes one trigger action id from {@link HardwareTriggerPrefs}.
     * Returns an OUTCOME_* code; {@link #OUTCOME_SILENT} means no state change
     * and no feedback. Never throws for unknown actions.
     */
    public int performAction(String action) {
        if (action == null) return OUTCOME_SILENT;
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

    private boolean isMicRecordingActive() {
        return MicRecordingState.isActive();
    }

    private boolean isScreenRecordingActive() {
        return SharedPreferencesManager.getInstance(context).isScreenRecordingInProgress()
                && ServiceUtils.isServiceRunning(context, SCREEN_RECORDING_SERVICE);
    }

    private boolean isCameraRecordingActive() {
        return SharedPreferencesManager.getInstance(context).isRecordingInProgress();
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
        CameraType camera = SharedPreferencesManager.getInstance(context).getCameraSelection();
        Intent intent;
        if (camera != null && camera.isDual()) {
            intent = new Intent(context, DualCameraRecordingService.class);
            intent.setAction(Constants.INTENT_ACTION_START_DUAL_RECORDING);
        } else {
            intent = new Intent(context, RecordingService.class);
            intent.setAction(Constants.INTENT_ACTION_START_RECORDING);
        }
        ContextCompat.startForegroundService(context, intent);
        return OUTCOME_RECORDING;
    }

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
            stop.setComponent(new ComponentName(context.getPackageName(), SCREEN_RECORDING_SERVICE));
            stop.setAction(Constants.INTENT_ACTION_STOP_SCREEN_RECORDING);
            ContextCompat.startForegroundService(context, stop);
            return otherActive ? OUTCOME_RECORDING : OUTCOME_IDLE;
        }
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(context);
        boolean dual = ServiceUtils.isServiceRunning(context, DualCameraRecordingService.class)
                || (spm.getCameraSelection() != null && spm.getCameraSelection().isDual()
                    && spm.isRecordingInProgress());
        Intent stop = new Intent(context, dual ? DualCameraRecordingService.class : RecordingService.class);
        stop.setAction(dual
                ? Constants.INTENT_ACTION_STOP_DUAL_RECORDING
                : Constants.INTENT_ACTION_STOP_RECORDING);
        ContextCompat.startForegroundService(context, stop);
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
        intent.setComponent(new ComponentName(context.getPackageName(), MIC_RECORDING_SERVICE));
        try {
            ContextCompat.startForegroundService(context, intent);
            return true;
        } catch (Exception e) {
            FLog.w(TAG, "Mic trigger failed: " + action, e);
            return false;
        }
    }

    private int launchScreenCaptureConsent() {
        try {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(context.getPackageName(), SCREEN_PERMISSION_ACTIVITY));
            intent.putExtra(EXTRA_SCREEN_START_ON_GRANT, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            context.startActivity(intent);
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
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(context);
        CameraType current = spm.getCameraSelection();

        if (current != null && current.isDual()) {
            FLog.w(TAG, "Camera switch ignored: Dual mode cannot switch");
            return OUTCOME_SILENT;
        }

        CameraType target = (current == CameraType.FRONT) ? CameraType.BACK : CameraType.FRONT;

        if (spm.isRecordingInProgress()) {
            FLog.i(TAG, "Recording active, switching live " + current + " -> " + target);
            Intent switchIntent = new Intent(context, RecordingService.class);
            switchIntent.setAction(Constants.INTENT_ACTION_SWITCH_CAMERA);
            switchIntent.putExtra(Constants.INTENT_EXTRA_CAMERA_TYPE_SWITCH, target.name());
            ContextCompat.startForegroundService(context, switchIntent);
        } else {
            FLog.i(TAG, "Idle, persisting camera selection " + current + " -> " + target);
            spm.sharedPreferences.edit()
                    .putString(Constants.PREF_CAMERA_SELECTION, target.name())
                    .apply();
        }
        return target == CameraType.FRONT ? OUTCOME_CAMERA_FRONT : OUTCOME_CAMERA_BACK;
    }

    private int takePhoto() {
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(context);
        if (spm.isRecordingInProgress()) {
            boolean dual = spm.getCameraSelection() != null && spm.getCameraSelection().isDual();
            Intent capture = new Intent(context, dual ? DualCameraRecordingService.class : RecordingService.class);
            capture.setAction(Constants.INTENT_ACTION_CAPTURE_PHOTO);
            ContextCompat.startForegroundService(context, capture);
            return OUTCOME_OK;
        }
        Intent photo = new Intent(context, PhotoCaptureActivity.class);
        photo.setAction(Intent.ACTION_VIEW);
        photo.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        context.startActivity(photo);
        return OUTCOME_OK;
    }

    private int takeScreenshot() {
        if (!FadRecScreenshotAccessibilityService.isServiceEnabled(context)) {
            FLog.w(TAG, "Screenshot trigger ignored: screenshot access is off");
            return OUTCOME_SILENT;
        }
        Intent shot = new Intent(Constants.ACTION_TRIGGER_FADREC_SCREENSHOT);
        shot.setPackage(context.getPackageName());
        context.sendBroadcast(shot);
        return OUTCOME_OK;
    }

    private void launchApp() {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    // ---------------------------------------------------------------------
    // Mute controls
    // ---------------------------------------------------------------------

    private int resolveMuteTarget() {
        if (isMicRecordingActive()) return TARGET_MIC;
        if (isScreenRecordingActive()) return TARGET_SCREEN;
        if (isCameraRecordingActive()) return TARGET_CAMERA;
        String mode = SharedPreferencesManager.getInstance(context).getCurrentRecordingMode();
        if (Constants.MODE_FADMIC.equals(mode)) return TARGET_MIC;
        if (Constants.MODE_FADREC.equals(mode)) return TARGET_SCREEN;
        return TARGET_CAMERA;
    }

    private boolean isMutedForTarget(int target) {
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(context);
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
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(context);
        try {
            if (target == TARGET_MIC) {
                MicRecordingState.setMuted(muted);
                if (isMicRecordingActive()) {
                    Intent intent = new Intent(Constants.INTENT_ACTION_SET_MIC_MUTED);
                    intent.setComponent(new ComponentName(context.getPackageName(), MIC_RECORDING_SERVICE));
                    intent.putExtra(Constants.EXTRA_MIC_MUTED, muted);
                    ContextCompat.startForegroundService(context, intent);
                }
                return true;
            }
            if (target == TARGET_SCREEN) {
                spm.setScreenRecordingMuted(muted);
                if (isScreenRecordingActive()) {
                    Intent intent = new Intent(Constants.INTENT_ACTION_SET_SCREEN_RECORDING_MUTE);
                    intent.setComponent(new ComponentName(context.getPackageName(), SCREEN_RECORDING_SERVICE));
                    intent.putExtra(Constants.EXTRA_SCREEN_RECORDING_MUTED, muted);
                    ContextCompat.startForegroundService(context, intent);
                }
                return true;
            }
            spm.setAudioMuted(muted);
            if (isCameraRecordingActive()) {
                Intent intent = new Intent(context, RecordingService.class);
                intent.setAction(Constants.INTENT_ACTION_SET_AUDIO_MUTED);
                intent.putExtra(Constants.EXTRA_AUDIO_MUTED, muted);
                ContextCompat.startForegroundService(context, intent);
            }
            return true;
        } catch (Exception e) {
            FLog.w(TAG, "Mute dispatch failed", e);
            return false;
        }
    }

    // ---------------------------------------------------------------------
    // Outcome / haptic helpers
    // ---------------------------------------------------------------------

    static String slotSuffixForOutcome(int outcome) {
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

    public static String outcomeName(int outcome) {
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

    /**
     * Plays the end-state haptic configured for the given trigger profile,
     * if the outcome is not silent. No-op when the profile has no haptic set.
     */
    public static void playOutcomeHaptic(@NonNull Context context,
                                         String triggerProfile,
                                         int outcome) {
        if (outcome == OUTCOME_SILENT) return;
        if (!HardwareTriggerPrefs.isValidTriggerProfile(triggerProfile)) return;
        String hapticKey = HardwareTriggerPrefs.slotKey(
                triggerProfile, slotSuffixForOutcome(outcome));
        HapticFeedbackPlayer.play(context,
                HardwareTriggerPrefs.getHaptic(context, hapticKey),
                HardwareTriggerPrefs.getHapticCount(context, hapticKey),
                HardwareTriggerPrefs.getHapticDurationMs(context, hapticKey));
    }
}
