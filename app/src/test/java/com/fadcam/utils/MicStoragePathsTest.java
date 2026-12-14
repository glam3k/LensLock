package com.fadcam.utils;

import static org.junit.Assert.assertEquals;

import com.fadcam.Constants;

import org.junit.Test;

public class MicStoragePathsTest {

    @Test
    public void micCategoryMapsToMicFolder() {
        assertEquals("Mic", RecordingStoragePaths.folderNameForCategory(
                RecordingStoragePaths.Category.MIC));
        assertEquals(RecordingStoragePaths.Category.MIC,
                RecordingStoragePaths.categoryFromFolderName("Mic"));
    }

    @Test
    public void micFilePrefixIsStable() {
        assertEquals("FadMic_", Constants.RECORDING_FILE_PREFIX_FADMIC);
    }
}
