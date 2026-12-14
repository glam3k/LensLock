package com.fadcam.mic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MicQualityTest {

    @Test
    public void voiceIsLowBitrateMono() {
        MicQuality q = MicQuality.fromId(MicQuality.VOICE);
        assertEquals(64_000, q.bitrate);
        assertEquals(48_000, q.sampleRate);
        assertEquals(1, q.channels);
    }

    @Test
    public void standardIsDefaultForUnknownValues() {
        MicQuality q = MicQuality.fromId("not-a-preset");
        assertEquals(MicQuality.STANDARD, q.id);
        assertEquals(128_000, q.bitrate);
        assertEquals(1, q.channels);
    }

    @Test
    public void highIsStereo() {
        MicQuality q = MicQuality.fromId(MicQuality.HIGH);
        assertEquals(192_000, q.bitrate);
        assertEquals(2, q.channels);
    }

    @Test
    public void idsAreStableAndOrdered() {
        String[] ids = MicQuality.ids();
        assertEquals(MicQuality.VOICE, ids[0]);
        assertEquals(MicQuality.STANDARD, ids[1]);
        assertEquals(MicQuality.HIGH, ids[2]);
        for (String id : ids) {
            assertTrue(id, MicQuality.fromId(id).id.equals(id));
        }
    }
}
