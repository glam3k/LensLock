package com.fadcam.mic;

/** Fixed microphone quality presets used by the standalone mic recorder. */
public final class MicQuality {
    public static final String VOICE = "voice";
    public static final String STANDARD = "standard";
    public static final String HIGH = "high";

    public final String id;
    public final int bitrate;
    public final int sampleRate;
    public final int channels;

    private MicQuality(String id, int bitrate, int sampleRate, int channels) {
        this.id = id;
        this.bitrate = bitrate;
        this.sampleRate = sampleRate;
        this.channels = channels;
    }

    public static MicQuality fromId(String id) {
        if (VOICE.equals(id)) return new MicQuality(VOICE, 64_000, 48_000, 1);
        if (HIGH.equals(id)) return new MicQuality(HIGH, 192_000, 48_000, 2);
        return new MicQuality(STANDARD, 128_000, 48_000, 1);
    }

    public static String normalize(String id) {
        return fromId(id).id;
    }

    public static String[] ids() {
        return new String[]{VOICE, STANDARD, HIGH};
    }
}
