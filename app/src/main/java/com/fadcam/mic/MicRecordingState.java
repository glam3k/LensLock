package com.fadcam.mic;

/** Process-local mic recording state, used to keep self-healing away from live files. */
public final class MicRecordingState {
    public static final String NONE = "NONE";
    public static final String RECORDING = "RECORDING";
    public static final String PAUSED = "PAUSED";

    private static volatile String state = NONE;
    private static volatile boolean muted;

    private MicRecordingState() {
    }

    public static String get() {
        return state;
    }

    public static void set(String newState) {
        state = newState == null ? NONE : newState;
    }

    public static boolean isActive() {
        return RECORDING.equals(state) || PAUSED.equals(state);
    }

    public static boolean isMuted() {
        return muted;
    }

    public static void setMuted(boolean value) {
        muted = value;
    }
}
