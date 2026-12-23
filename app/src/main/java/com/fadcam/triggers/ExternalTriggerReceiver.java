package com.fadcam.triggers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.fadcam.FLog;

/**
 * Opt-in external trigger API. Automation apps (Button Mapper, Key Mapper,
 * Tasker, MacroDroid, ...) or adb/root helpers send the broadcast
 * {@link #ACTION_TRIGGER} with an action id in {@link #EXTRA_TRIGGER_ACTION}
 * to run the same trigger action a hardware shortcut would run.
 *
 * <p>The resulting end state uses the haptic profile configured in Settings
 * under Triggers -> External broadcast haptics (default: the
 * {@code external_trigger} profile). An optional {@link #EXTRA_TRIGGER_PROFILE}
 * can instead point at one of the volume-key trigger profiles to reuse its
 * haptics.
 *
 * <p>Disabled by default; enable it under Settings -> Triggers -> External
 * triggers -> External trigger broadcasts. The caller is responsible for capturing the
 * physical buttons (e.g. while the screen is off); this receiver only executes
 * LensLock actions.
 */
public class ExternalTriggerReceiver extends BroadcastReceiver {

    private static final String TAG = "ExternalTriggerReceiver";

    /** Broadcast action accepted by this receiver. */
    public static final String ACTION_TRIGGER = "com.lenslock.action.TRIGGER";

    /**
     * Required string extra: one of the HardwareTriggerPrefs.ACTION_* ids
     * (camera/screen/mic start-stop-toggle, take_photo, switch_camera,
     * screenshot, open_app, mute_audio, unmute_audio, toggle_mute).
     */
    public static final String EXTRA_TRIGGER_ACTION = "trigger_action";

    /**
     * Optional string extra selecting the haptic profile to play:
     * {@code external_trigger} (default),
     * {@code trigger_volume_down_double}, {@code trigger_volume_up_double} or
     * {@code trigger_both_volumes}. Unknown values fall back to the external
     * profile.
     */
    public static final String EXTRA_TRIGGER_PROFILE = "trigger_profile";

    @Override
    public void onReceive(@NonNull Context context, Intent intent) {
        if (intent == null || !ACTION_TRIGGER.equals(intent.getAction())) {
            return;
        }
        if (!HardwareTriggerPrefs.isExternalTriggerApiEnabled(context)) {
            FLog.w(TAG, "External trigger ignored: disabled in Triggers settings");
            setOrderedResult("DISABLED", false);
            return;
        }
        String action = intent.getStringExtra(EXTRA_TRIGGER_ACTION);
        if (action == null || action.trim().isEmpty()) {
            FLog.w(TAG, "External trigger ignored: missing " + EXTRA_TRIGGER_ACTION);
            setOrderedResult("MISSING_ACTION", false);
            return;
        }
        String profile = intent.getStringExtra(EXTRA_TRIGGER_PROFILE);
        if (!HardwareTriggerPrefs.isValidTriggerProfile(profile)) {
            profile = HardwareTriggerPrefs.PROFILE_EXTERNAL;
        }

        int outcome;
        try {
            TriggerActionExecutor executor = new TriggerActionExecutor(context);
            outcome = executor.performAction(action.trim());
            TriggerActionExecutor.playOutcomeHaptic(context, profile, outcome);
            FLog.i(TAG, "External trigger action=" + action
                    + " profile=" + profile
                    + " outcome=" + TriggerActionExecutor.outcomeName(outcome));
        } catch (Exception e) {
            outcome = TriggerActionExecutor.OUTCOME_SILENT;
            FLog.w(TAG, "External trigger failed: " + action, e);
        }
        setOrderedResult(TriggerActionExecutor.outcomeName(outcome),
                outcome != TriggerActionExecutor.OUTCOME_SILENT);
    }

    private void setOrderedResult(String resultText, boolean executed) {
        // Informational for callers that send an ordered broadcast
        // (adb shell am broadcast --ordered / Tasker ordered intent).
        try {
            if (isOrderedBroadcast()) {
                setResultCode(executed ? 0 : 1);
                setResultData(resultText);
            }
        } catch (Exception ignored) {
        }
    }
}
