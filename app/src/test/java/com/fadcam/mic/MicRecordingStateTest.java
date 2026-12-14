package com.fadcam.mic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Test;

public class MicRecordingStateTest {

    @After
    public void reset() {
        MicRecordingState.set(MicRecordingState.NONE);
        MicRecordingState.setMuted(false);
    }

    @Test
    public void recordingAndPausedAreActive() {
        MicRecordingState.set(MicRecordingState.RECORDING);
        assertTrue(MicRecordingState.isActive());
        MicRecordingState.set(MicRecordingState.PAUSED);
        assertTrue(MicRecordingState.isActive());
        MicRecordingState.set(MicRecordingState.NONE);
        assertFalse(MicRecordingState.isActive());
    }

    @Test
    public void muteIsIndependentOfRecordingState() {
        MicRecordingState.setMuted(true);
        assertTrue(MicRecordingState.isMuted());
        assertFalse(MicRecordingState.isActive());
        MicRecordingState.set(MicRecordingState.RECORDING);
        assertTrue(MicRecordingState.isMuted());
    }

    @Test
    public void nullStateFallsBackToNone() {
        MicRecordingState.set(null);
        assertEquals(MicRecordingState.NONE, MicRecordingState.get());
    }
}
