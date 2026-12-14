package com.fadcam.triggers;

import android.content.Context;
import android.content.SharedPreferences;

/** Shared storage for global hardware trigger mappings. */
public final class HardwareTriggerPrefs {

    public static final String PREFS = "hardware_triggers";
    public static final String KEY_ENABLED = "enabled";

    public static final String TRIGGER_VOLUME_DOWN = "trigger_volume_down_double";
    public static final String TRIGGER_VOLUME_UP = "trigger_volume_up_double";
    public static final String TRIGGER_BOTH_VOLUMES = "trigger_both_volumes";
    public static final String TRIGGER_SCREEN_LOCK = "trigger_screen_lock";

    public static final String ACTION_NONE = "none";
    public static final String ACTION_START_RECORDING = "start_recording";
    public static final String ACTION_STOP_RECORDING = "stop_recording";
    public static final String ACTION_TOGGLE_RECORDING = "toggle_recording";
    public static final String ACTION_TAKE_PHOTO = "take_photo";
    public static final String ACTION_SWITCH_CAMERA = "switch_camera";
    public static final String ACTION_TOGGLE_TORCH = "toggle_torch";
    public static final String ACTION_SCREENSHOT = "screenshot";
    public static final String ACTION_LOCK_SCREEN = "lock_screen";
    public static final String ACTION_OPEN_APP = "open_app";
    public static final String ACTION_MUTE = "mute_audio";
    public static final String ACTION_UNMUTE = "unmute_audio";
    public static final String ACTION_TOGGLE_MUTE = "toggle_mute";

    private HardwareTriggerPrefs() {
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

    public static String getAction(Context context, String triggerKey) {
        return prefs(context).getString(triggerKey, ACTION_NONE);
    }

    public static void setAction(Context context, String triggerKey, String action) {
        prefs(context).edit().putString(triggerKey, action == null ? ACTION_NONE : action).apply();
    }
}
