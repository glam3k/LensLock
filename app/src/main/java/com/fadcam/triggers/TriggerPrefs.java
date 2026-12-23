package com.fadcam.triggers;

import android.content.Context;
import android.content.SharedPreferences;

/** Shared storage for trigger mappings, external broadcast opt-in and end-state haptics. */
public final class TriggerPrefs {

    /** Legacy file name kept unchanged so existing settings survive updates. */
    public static final String PREFS = "hardware_triggers";
    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_ALLOW_WHILE_LOCKED = "allow_when_locked";
    public static final String KEY_EXTERNAL_TRIGGERS_ENABLED = "external_triggers_enabled";

    /** Synthetic haptic profile used by the external broadcast trigger API. */
    public static final String PROFILE_EXTERNAL = "external_trigger";

    public static final String TRIGGER_VOLUME_DOWN = "trigger_volume_down_double";
    public static final String TRIGGER_VOLUME_UP = "trigger_volume_up_double";
    public static final String TRIGGER_BOTH_VOLUMES = "trigger_both_volumes";

    public static final String ACTION_NONE = "none";

    public static final String ACTION_START_CAMERA_RECORDING = "start_camera_recording";
    public static final String ACTION_STOP_CAMERA_RECORDING = "stop_camera_recording";
    public static final String ACTION_TOGGLE_CAMERA_RECORDING = "toggle_camera_recording";

    public static final String ACTION_START_SCREEN_RECORDING = "start_screen_recording";
    public static final String ACTION_STOP_SCREEN_RECORDING = "stop_screen_recording";
    public static final String ACTION_TOGGLE_SCREEN_RECORDING = "toggle_screen_recording";

    public static final String ACTION_START_MIC_RECORDING = "start_mic_recording";
    public static final String ACTION_STOP_MIC_RECORDING = "stop_mic_recording";
    public static final String ACTION_TOGGLE_MIC_RECORDING = "toggle_mic_recording";

    public static final String ACTION_TAKE_PHOTO = "take_photo";
    public static final String ACTION_SWITCH_CAMERA = "switch_camera";
    public static final String ACTION_SCREENSHOT = "screenshot";
    public static final String ACTION_OPEN_APP = "open_app";
    public static final String ACTION_MUTE = "mute_audio";
    public static final String ACTION_UNMUTE = "unmute_audio";
    public static final String ACTION_TOGGLE_MUTE = "toggle_mute";

    /**
     * Optional haptic confirmation played when a trigger's action actually executes.
     * Tick and click repeat {@link #getHapticCount} times; vibration runs for
     * {@link #getHapticDurationMs} milliseconds.
     */
    public static final String HAPTIC_OFF = com.fadcam.haptics.HapticFeedbackPlayer.STYLE_OFF;
    public static final String HAPTIC_TICK = com.fadcam.haptics.HapticFeedbackPlayer.STYLE_TICK;
    public static final String HAPTIC_CLICK = com.fadcam.haptics.HapticFeedbackPlayer.STYLE_CLICK;
    public static final String HAPTIC_VIBRATION = com.fadcam.haptics.HapticFeedbackPlayer.STYLE_VIBRATION;

    public static final int HAPTIC_DEFAULT_COUNT = com.fadcam.haptics.HapticFeedbackPlayer.DEFAULT_COUNT;
    public static final int HAPTIC_MIN_COUNT = com.fadcam.haptics.HapticFeedbackPlayer.MIN_COUNT;
    public static final int HAPTIC_MAX_COUNT = com.fadcam.haptics.HapticFeedbackPlayer.MAX_COUNT;

    public static final int HAPTIC_DEFAULT_DURATION_MS = com.fadcam.haptics.HapticFeedbackPlayer.DEFAULT_DURATION_MS;
    public static final int HAPTIC_MIN_DURATION_MS = com.fadcam.haptics.HapticFeedbackPlayer.MIN_DURATION_MS;
    public static final int HAPTIC_MAX_DURATION_MS = com.fadcam.haptics.HapticFeedbackPlayer.MAX_DURATION_MS;

    /**
     * End-state haptic slots. Stateful actions expose one configured pattern per
     * possible outcome; single-outcome actions use an empty suffix (the trigger
     * key itself), which keeps their existing preference keys unchanged.
     */
    public static final String SLOT_GENERIC = "";
    public static final String SLOT_RECORDING = "_recording";
    public static final String SLOT_IDLE = "_idle";
    public static final String SLOT_CAMERA_BACK = "_camera_back";
    public static final String SLOT_CAMERA_FRONT = "_camera_front";
    public static final String SLOT_MUTED = "_muted";
    public static final String SLOT_UNMUTED = "_unmuted";

    private static final String HAPTIC_SUFFIX = "_haptic";
    private static final String HAPTIC_COUNT_SUFFIX = "_haptic_count";
    private static final String HAPTIC_DURATION_SUFFIX = "_haptic_duration_ms";

    // Values stored by the initial fixed-style iteration; mapped on read.
    private static final String LEGACY_DOUBLE_CLICK = "double_click";
    private static final String LEGACY_SHORT_VIBRATION = "short_vibration";
    private static final String LEGACY_LONG_VIBRATION = "long_vibration";

    private TriggerPrefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    /** Whether volume-key triggers are honored while the keyguard is locked. Default on. */
    public static boolean isAllowedWhileLocked(Context context) {
        return prefs(context).getBoolean(KEY_ALLOW_WHILE_LOCKED, true);
    }

    public static void setAllowedWhileLocked(Context context, boolean allow) {
        prefs(context).edit().putBoolean(KEY_ALLOW_WHILE_LOCKED, allow).apply();
    }

    /** Opt-in external broadcast trigger API (off by default). */
    public static boolean isExternalTriggerApiEnabled(Context context) {
        return prefs(context).getBoolean(KEY_EXTERNAL_TRIGGERS_ENABLED, false);
    }

    public static void setExternalTriggerApiEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_EXTERNAL_TRIGGERS_ENABLED, enabled).apply();
    }

    /** True for hardware trigger keys and the external broadcast profile. */
    public static boolean isValidTriggerProfile(String profile) {
        return TRIGGER_VOLUME_DOWN.equals(profile)
                || TRIGGER_VOLUME_UP.equals(profile)
                || TRIGGER_BOTH_VOLUMES.equals(profile)
                || PROFILE_EXTERNAL.equals(profile);
    }

    public static String getAction(Context context, String triggerKey) {
        return prefs(context).getString(triggerKey, ACTION_NONE);
    }

    public static void setAction(Context context, String triggerKey, String action) {
        prefs(context).edit().putString(triggerKey, action == null ? ACTION_NONE : action).apply();
    }

    /**
     * End-state haptic slots exposed for an action, in display order.
     * Empty for None; a single generic slot for one-outcome actions; two state
     * slots for recording, camera-switch and mute actions.
     */
    public static String[] stateSlotsForAction(String action) {
        if (action == null || ACTION_NONE.equals(action)) {
            return new String[0];
        }
        if (ACTION_START_CAMERA_RECORDING.equals(action)
                || ACTION_STOP_CAMERA_RECORDING.equals(action)
                || ACTION_TOGGLE_CAMERA_RECORDING.equals(action)
                || ACTION_START_SCREEN_RECORDING.equals(action)
                || ACTION_STOP_SCREEN_RECORDING.equals(action)
                || ACTION_TOGGLE_SCREEN_RECORDING.equals(action)
                || ACTION_START_MIC_RECORDING.equals(action)
                || ACTION_STOP_MIC_RECORDING.equals(action)
                || ACTION_TOGGLE_MIC_RECORDING.equals(action)) {
            return new String[]{SLOT_RECORDING, SLOT_IDLE};
        }
        if (ACTION_SWITCH_CAMERA.equals(action)) {
            return new String[]{SLOT_CAMERA_BACK, SLOT_CAMERA_FRONT};
        }
        if (ACTION_MUTE.equals(action) || ACTION_UNMUTE.equals(action)
                || ACTION_TOGGLE_MUTE.equals(action)) {
            return new String[]{SLOT_MUTED, SLOT_UNMUTED};
        }
        return new String[]{SLOT_GENERIC};
    }

    /** Preference key for one outcome slot of a trigger. */
    public static String slotKey(String triggerKey, String slotSuffix) {
        return triggerKey + (slotSuffix == null ? SLOT_GENERIC : slotSuffix);
    }

    private static String rawHaptic(Context context, String triggerKey) {
        return prefs(context).getString(triggerKey + HAPTIC_SUFFIX, HAPTIC_OFF);
    }

    public static String getHaptic(Context context, String triggerKey) {
        String raw = rawHaptic(context, triggerKey);
        if (HAPTIC_TICK.equals(raw) || HAPTIC_CLICK.equals(raw) || HAPTIC_VIBRATION.equals(raw)) {
            return raw;
        }
        if (LEGACY_DOUBLE_CLICK.equals(raw)) return HAPTIC_CLICK;
        if (LEGACY_SHORT_VIBRATION.equals(raw) || LEGACY_LONG_VIBRATION.equals(raw)) {
            return HAPTIC_VIBRATION;
        }
        return HAPTIC_OFF;
    }

    public static void setHaptic(Context context, String triggerKey, String style) {
        prefs(context).edit()
                .putString(triggerKey + HAPTIC_SUFFIX, style == null ? HAPTIC_OFF : style)
                .apply();
    }

    /** Repetition count for tick/click feedback for this trigger (1-5). */
    public static int getHapticCount(Context context, String triggerKey) {
        String raw = rawHaptic(context, triggerKey);
        int fallback = LEGACY_DOUBLE_CLICK.equals(raw) ? 2 : HAPTIC_DEFAULT_COUNT;
        int value = prefs(context).getInt(triggerKey + HAPTIC_COUNT_SUFFIX, fallback);
        return Math.max(HAPTIC_MIN_COUNT, Math.min(HAPTIC_MAX_COUNT, value));
    }

    public static void setHapticCount(Context context, String triggerKey, int count) {
        int clamped = Math.max(HAPTIC_MIN_COUNT, Math.min(HAPTIC_MAX_COUNT, count));
        prefs(context).edit().putInt(triggerKey + HAPTIC_COUNT_SUFFIX, clamped).apply();
    }

    /** Vibration duration in milliseconds for vibration feedback on this trigger. */
    public static int getHapticDurationMs(Context context, String triggerKey) {
        String raw = rawHaptic(context, triggerKey);
        int fallback = HAPTIC_DEFAULT_DURATION_MS;
        if (LEGACY_SHORT_VIBRATION.equals(raw)) fallback = 50;
        else if (LEGACY_LONG_VIBRATION.equals(raw)) fallback = 200;
        int value = prefs(context).getInt(triggerKey + HAPTIC_DURATION_SUFFIX, fallback);
        return Math.max(HAPTIC_MIN_DURATION_MS,
                Math.min(HAPTIC_MAX_DURATION_MS, value));
    }

    public static void setHapticDurationMs(Context context, String triggerKey, int durationMs) {
        int clamped = Math.max(HAPTIC_MIN_DURATION_MS,
                Math.min(HAPTIC_MAX_DURATION_MS, durationMs));
        prefs(context).edit().putInt(triggerKey + HAPTIC_DURATION_SUFFIX, clamped).apply();
    }
}
