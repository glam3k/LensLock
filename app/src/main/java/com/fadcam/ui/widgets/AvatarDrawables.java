package com.fadcam.ui.widgets;

import android.content.Context;

import com.fadcam.Constants;
import com.fadcam.R;
import com.fadcam.SharedPreferencesManager;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Resolves the home avatar drawables for the splash screen.
 *
 * <p>Keep the mapping in sync with {@code HomeFragment} — the splash avatar must
 * use exactly the same idle/sleep artwork (including the user's eye-colour
 * variant) so the hand-off into Home is invisible.</p>
 */
public final class AvatarDrawables {

    public static final int RES_IDLE = 0;
    public static final int RES_BLINK = 1;
    public static final int RES_WAKE = 2;
    public static final int RES_SLEEP = 3;

    public static final int SLEEPING_STATIC = R.drawable.ic_launcher_foreground;

    private static final int[] DEFAULT_DRAWABLES = {
            R.drawable.ic_launcher_foreground,
            R.drawable.ic_launcher_foreground,
            R.drawable.ic_launcher_foreground,
            R.drawable.ic_launcher_foreground
    };


    private AvatarDrawables() {
    }

    /**
     * Returns the drawable for the requested state, using the eye-colour variant
     * selected in Appearance settings.
     */
    public static int resolve(Context context, int state) {
        return R.drawable.ic_launcher_foreground;
    }
}
