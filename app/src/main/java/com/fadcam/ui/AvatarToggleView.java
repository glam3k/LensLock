package com.fadcam.ui;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.Nullable;

import androidx.appcompat.widget.SwitchCompat;

/**
 * Neutral toggle used across LensLock.
 *
 * <p>Historically this was the FadCam eyeball-avatar switch. It is now a thin
 * {@link SwitchCompat} wrapper so existing layouts and code (which expect a
 * drop-in SwitchCompat-style API) keep working without an eyeball mascot.</p>
 *
 * <p>The old fixed square sizes (52dp/44dp/…) are ignored: the switch measures at
 * its natural size and is centred by the surrounding layout.</p>
 */
public class AvatarToggleView extends SwitchCompat {

    public AvatarToggleView(Context context) {
        super(context);
    }

    public AvatarToggleView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public AvatarToggleView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    /** Drop-in compatibility with the old avatar API (the animate flag is ignored). */
    public void setChecked(boolean checked, boolean animate) {
        setChecked(checked);
    }

    /** Kept for call-site compatibility; dims the control when disabled. */
    public void setDimWhenOff(boolean dim) {
        setAlpha(dim ? 0.6f : 1f);
    }

    /** No-op: eye tinting was part of the removed avatar mascot. */
    public void setEyeColor(int color) {
    }

    /** No-op: eye tinting was part of the removed avatar mascot. */
    public int getEyeColor() {
        return 0;
    }

}
