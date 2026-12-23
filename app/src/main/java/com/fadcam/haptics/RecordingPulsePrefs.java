package com.fadcam.haptics;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Preferences for the optional periodic "still recording" haptic reminder.
 * Two independent profiles: Video (Camera + Screen recordings) and Audio (Mic).
 */
public final class RecordingPulsePrefs {

    public enum Profile {
        VIDEO("video"),
        AUDIO("audio");

        final String key;

        Profile(String key) {
            this.key = key;
        }
    }

    public static final int MIN_INTERVAL_SECONDS = 5;
    public static final int MAX_INTERVAL_SECONDS = 600;
    public static final int DEFAULT_INTERVAL_SECONDS = 30;

    private static final String PREFS = "recording_haptic_pulse";

    private RecordingPulsePrefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(Profile profile, String suffix) {
        return profile.key + "_" + suffix;
    }

    public static String getStyle(Context context, Profile profile) {
        String raw = prefs(context).getString(
                key(profile, "style"), HapticFeedbackPlayer.STYLE_OFF);
        return HapticFeedbackPlayer.isSupportedStyle(raw)
                ? raw
                : HapticFeedbackPlayer.STYLE_OFF;
    }

    public static void setStyle(Context context, Profile profile, String style) {
        String normalized = HapticFeedbackPlayer.isSupportedStyle(style)
                ? style
                : HapticFeedbackPlayer.STYLE_OFF;
        prefs(context).edit().putString(key(profile, "style"), normalized).apply();
    }

    /** True when this profile has a non-Off style configured. */
    public static boolean isActive(Context context, Profile profile) {
        return !HapticFeedbackPlayer.STYLE_OFF.equals(getStyle(context, profile));
    }

    public static int getCount(Context context, Profile profile) {
        int value = prefs(context).getInt(
                key(profile, "count"), HapticFeedbackPlayer.DEFAULT_COUNT);
        return Math.max(HapticFeedbackPlayer.MIN_COUNT,
                Math.min(HapticFeedbackPlayer.MAX_COUNT, value));
    }

    public static void setCount(Context context, Profile profile, int count) {
        int clamped = Math.max(HapticFeedbackPlayer.MIN_COUNT,
                Math.min(HapticFeedbackPlayer.MAX_COUNT, count));
        prefs(context).edit().putInt(key(profile, "count"), clamped).apply();
    }

    public static int getDurationMs(Context context, Profile profile) {
        int value = prefs(context).getInt(
                key(profile, "duration_ms"), HapticFeedbackPlayer.DEFAULT_DURATION_MS);
        return Math.max(HapticFeedbackPlayer.MIN_DURATION_MS,
                Math.min(HapticFeedbackPlayer.MAX_DURATION_MS, value));
    }

    public static void setDurationMs(Context context, Profile profile, int durationMs) {
        int clamped = Math.max(HapticFeedbackPlayer.MIN_DURATION_MS,
                Math.min(HapticFeedbackPlayer.MAX_DURATION_MS, durationMs));
        prefs(context).edit().putInt(key(profile, "duration_ms"), clamped).apply();
    }

    public static int getIntervalSeconds(Context context, Profile profile) {
        int value = prefs(context).getInt(
                key(profile, "interval_s"), DEFAULT_INTERVAL_SECONDS);
        return Math.max(MIN_INTERVAL_SECONDS, Math.min(MAX_INTERVAL_SECONDS, value));
    }

    public static void setIntervalSeconds(Context context, Profile profile, int seconds) {
        int clamped = Math.max(MIN_INTERVAL_SECONDS, Math.min(MAX_INTERVAL_SECONDS, seconds));
        prefs(context).edit().putInt(key(profile, "interval_s"), clamped).apply();
    }

    /** Restores both profiles to Off / defaults (used by Haptics Reset). */
    public static void resetAll(Context context) {
        prefs(context).edit().clear().apply();
    }
}
