package com.fadcam.haptics;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Periodic tactile "still recording" reminder. Recording services call
 * {@link #start} when recording actually begins or resumes, {@link #pause} when
 * paused, and {@link #stop} when recording ends.
 *
 * Timing rules:
 * <ul>
 *   <li>The first pulse fires one full interval after start (never immediately).</li>
 *   <li>Pause cancels the pending pulse; resume restarts the interval from zero.</li>
 *   <li>Stop/destroy cancels the pending pulse.</li>
 *   <li>Off style or the app-wide Haptics master switch suppresses firing.</li>
 * </ul>
 * State is confined to the main looper (public calls post there), so services
 * may call these methods from worker threads as well. No extra service or wake
 * lock is needed because the recording service already keeps the process alive.
 */
public final class RecordingHapticPulse {

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static final Set<RecordingPulsePrefs.Profile> ACTIVE =
            EnumSet.noneOf(RecordingPulsePrefs.Profile.class);
    private static final Map<RecordingPulsePrefs.Profile, Runnable> PENDING =
            new EnumMap<>(RecordingPulsePrefs.Profile.class);

    private RecordingHapticPulse() {
    }

    /** Recording started or resumed: (re)schedule the next pulse from zero. */
    public static void start(Context context, RecordingPulsePrefs.Profile profile) {
        if (context == null || profile == null) return;
        final Context app = context.getApplicationContext();
        HANDLER.post(() -> {
            ACTIVE.add(profile);
            cancelPendingLocked(profile);
            scheduleLocked(app, profile);
        });
    }

    /** Recording paused: suspend pulses until the next {@link #start}. */
    public static void pause(RecordingPulsePrefs.Profile profile) {
        if (profile == null) return;
        HANDLER.post(() -> {
            ACTIVE.remove(profile);
            cancelPendingLocked(profile);
        });
    }

    /** Recording stopped or service destroyed. */
    public static void stop(RecordingPulsePrefs.Profile profile) {
        if (profile == null) return;
        HANDLER.post(() -> {
            ACTIVE.remove(profile);
            cancelPendingLocked(profile);
        });
    }

    /** Applies changed preferences immediately to any active recording profile. */
    public static void refresh(Context context) {
        if (context == null) return;
        final Context app = context.getApplicationContext();
        HANDLER.post(() -> {
            for (RecordingPulsePrefs.Profile profile : RecordingPulsePrefs.Profile.values()) {
                if (ACTIVE.contains(profile)) {
                    cancelPendingLocked(profile);
                    scheduleLocked(app, profile);
                }
            }
        });
    }

    /** Main looper only. */
    private static void scheduleLocked(final Context app,
                                       final RecordingPulsePrefs.Profile profile) {
        if (!RecordingPulsePrefs.isActive(app, profile)) return;
        long intervalMs = RecordingPulsePrefs.getIntervalSeconds(app, profile) * 1000L;
        Runnable reminder = new Runnable() {
            @Override
            public void run() {
                if (PENDING.get(profile) != this) return;
                PENDING.remove(profile);
                if (!ACTIVE.contains(profile)) return;
                if (!RecordingPulsePrefs.isActive(app, profile)) return;
                HapticFeedbackPlayer.play(app,
                        RecordingPulsePrefs.getStyle(app, profile),
                        RecordingPulsePrefs.getCount(app, profile),
                        RecordingPulsePrefs.getDurationMs(app, profile));
                if (ACTIVE.contains(profile)) {
                    scheduleLocked(app, profile);
                }
            }
        };
        PENDING.put(profile, reminder);
        HANDLER.postDelayed(reminder, intervalMs);
    }

    /** Main looper only. */
    private static void cancelPendingLocked(RecordingPulsePrefs.Profile profile) {
        Runnable pending = PENDING.remove(profile);
        if (pending != null) {
            HANDLER.removeCallbacks(pending);
        }
    }
}
