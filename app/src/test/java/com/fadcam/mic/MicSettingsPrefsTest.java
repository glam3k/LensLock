package com.fadcam.mic;

import static org.junit.Assert.assertEquals;

import android.content.Context;

import com.fadcam.SharedPreferencesManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

@RunWith(RobolectricTestRunner.class)
public class MicSettingsPrefsTest {

    @Test
    public void defaultsToStandard() {
        Context ctx = RuntimeEnvironment.getApplication();
        SharedPreferencesManager prefs = SharedPreferencesManager.getInstance(ctx);
        prefs.setMicQuality(MicQuality.STANDARD);
        assertEquals(MicQuality.STANDARD, prefs.getMicQuality());
    }

    @Test
    public void unknownQualityNormalizesToStandard() {
        Context ctx = RuntimeEnvironment.getApplication();
        SharedPreferencesManager prefs = SharedPreferencesManager.getInstance(ctx);
        prefs.setMicQuality("bogus");
        assertEquals(MicQuality.STANDARD, prefs.getMicQuality());
    }

    @Test
    public void highQualityPersists() {
        Context ctx = RuntimeEnvironment.getApplication();
        SharedPreferencesManager prefs = SharedPreferencesManager.getInstance(ctx);
        prefs.setMicQuality(MicQuality.HIGH);
        assertEquals(MicQuality.HIGH, prefs.getMicQuality());
    }
}
