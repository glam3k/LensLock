package com.fadcam.haptics;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import com.fadcam.FLog;
import com.fadcam.SharedPreferencesManager;

/**
 * Shared haptic pattern player used by hardware-trigger feedback and the
 * periodic recording reminder.
 *
 * <ul>
 *   <li>{@link #STYLE_TICK}/{@link #STYLE_CLICK}: Android's predefined tick or
 *       click, repeated {@code count} times (spaced so each pulse registers).</li>
 *   <li>{@link #STYLE_VIBRATION}: one vibration of {@code durationMs}.</li>
 * </ul>
 * Every playback respects the app-wide Haptics master switch.
 */
public final class HapticFeedbackPlayer {

    private static final String TAG = "HapticFeedbackPlayer";

    public static final String STYLE_OFF = "off";
    public static final String STYLE_TICK = "tick";
    public static final String STYLE_CLICK = "click";
    public static final String STYLE_VIBRATION = "vibration";

    public static final int MIN_COUNT = 1;
    public static final int MAX_COUNT = 5;
    public static final int DEFAULT_COUNT = 1;

    public static final int MIN_DURATION_MS = 10;
    public static final int MAX_DURATION_MS = 1000;
    public static final int DEFAULT_DURATION_MS = 80;

    private static final Handler HAPTIC_HANDLER = new Handler(Looper.getMainLooper());
    private static Runnable pendingSequence;

    private HapticFeedbackPlayer() {
    }

    public static boolean isSupportedStyle(String style) {
        return STYLE_TICK.equals(style) || STYLE_CLICK.equals(style)
                || STYLE_VIBRATION.equals(style);
    }

    /** Cancels any in-flight click/tick repetition. */
    public static void cancelPending() {
        if (pendingSequence != null) {
            HAPTIC_HANDLER.removeCallbacks(pendingSequence);
            pendingSequence = null;
        }
    }

    /**
     * Plays one haptic reminder.
     *
     * @param style      one of the STYLE_* constants
     * @param count      repeat count for tick/click (clamped 1-5)
     * @param durationMs vibration length in ms (clamped 10-1000)
     */
    public static void play(Context context, String style, int count, int durationMs) {
        if (context == null || style == null || STYLE_OFF.equals(style)) {
            return;
        }
        if (!SharedPreferencesManager.getInstance(context).isHapticFeedbackEnabled()) {
            return;
        }
        try {
            Vibrator vibrator;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager manager = (VibratorManager) context.getSystemService(
                        Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = manager != null ? manager.getDefaultVibrator() : null;
            } else {
                vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (vibrator == null || !vibrator.hasVibrator()) return;

            // A new cue supersedes any still-running repetition sequence.
            cancelPending();

            if (STYLE_TICK.equals(style) || STYLE_CLICK.equals(style)) {
                final boolean tick = STYLE_TICK.equals(style);
                final int repeats = Math.max(MIN_COUNT, Math.min(MAX_COUNT, count));
                final long gapMs = tick ? 90L : 130L;
                final Vibrator v = vibrator;
                Runnable sequence = new Runnable() {
                    private int remaining = repeats;

                    @Override
                    public void run() {
                        playSingleClick(v, tick);
                        if (--remaining > 0) {
                            HAPTIC_HANDLER.postDelayed(this, gapMs);
                        } else {
                            pendingSequence = null;
                        }
                    }
                };
                pendingSequence = sequence;
                HAPTIC_HANDLER.post(sequence);
                return;
            }

            if (STYLE_VIBRATION.equals(style)) {
                long duration = Math.max(MIN_DURATION_MS,
                        Math.min(MAX_DURATION_MS, durationMs));
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(
                            duration, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vibrateLegacy(vibrator, duration);
                }
            }
        } catch (Exception e) {
            FLog.w(TAG, "Haptic feedback failed: " + style, e);
        }
    }

    @SuppressWarnings("deprecation")
    private static void playSingleClick(Vibrator vibrator, boolean tick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(tick
                    ? VibrationEffect.EFFECT_TICK
                    : VibrationEffect.EFFECT_CLICK));
        } else {
            long ms = tick ? 12L : 24L;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(
                        ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(ms);
            }
        }
    }

    @SuppressWarnings("deprecation")
    private static void vibrateLegacy(Vibrator vibrator, long durationMs) {
        vibrator.vibrate(durationMs);
    }
}
