package com.fadcam.triggers;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import com.fadcam.FLog;

/**
 * Optional global volume-key triggers. Volume keys are delivered to the service
 * through Android's accessibility key-event filtering while the display is
 * interactive (including the lock screen). Action execution and end-state
 * haptics live in {@link TriggerActionExecutor} so external broadcasts behave
 * identically.
 *
 * <p>Class name is intentionally retained: Android stores the enabled
 * accessibility component name in Settings.Secure, so renaming it would
 * disable the service for existing installs after an update.
 */
public class HardwareTriggerService extends AccessibilityService {

    private static final String TAG = "HardwareTriggerService";
    private static final long DOUBLE_TAP_MS = 420L;
    private static final long BOTH_VOLUMES_MS = 240L;

    private long lastVolumeDownTap = 0L;
    private long lastVolumeUpTap = 0L;
    private TriggerActionExecutor executor;

    @Override
    public void onCreate() {
        super.onCreate();
        executor = new TriggerActionExecutor(this);
    }

    public static boolean isServiceEnabled(Context context) {
        try {
            int enabled = Settings.Secure.getInt(context.getContentResolver(),
                    Settings.Secure.ACCESSIBILITY_ENABLED);
            if (enabled != 1) return false;
            String services = Settings.Secure.getString(context.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (services == null) return false;
            ComponentName component = new ComponentName(context, HardwareTriggerService.class);
            return services.contains(component.flattenToString());
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        try {
            AccessibilityServiceInfo info = getServiceInfo();
            if (info != null) {
                FLog.d(TAG, "service flags=" + info.flags + " capabilities=" + info.getCapabilities());
                info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
                setServiceInfo(info);
            }
        } catch (Exception e) {
            FLog.w(TAG, "Could not request key filtering", e);
        }
        FLog.d(TAG, "Volume-key triggers connected");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Key filtering does not require window events.
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        FLog.d(TAG, "onKeyEvent: " + (event == null ? "null" : event.getKeyCode() + " action=" + event.getAction()));
        if (event == null || event.getAction() != KeyEvent.ACTION_DOWN
                || event.getRepeatCount() > 0
                || !TriggerPrefs.isEnabled(this)) {
            return false;
        }
        // Optional gate: don't consume volume keys while the keyguard is locked.
        if (!TriggerPrefs.isAllowedWhileLocked(this) && isDeviceLocked()) {
            FLog.d(TAG, "Trigger ignored: device locked and Allow while locked is off");
            return false;
        }

        long now = SystemClock.uptimeMillis();
        if (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (now - lastVolumeUpTap <= BOTH_VOLUMES_MS
                    && hasAction(TriggerPrefs.TRIGGER_BOTH_VOLUMES)) {
                lastVolumeDownTap = 0;
                lastVolumeUpTap = 0;
                runMappedAction(TriggerPrefs.TRIGGER_BOTH_VOLUMES);
                return true;
            }
            if (now - lastVolumeDownTap <= DOUBLE_TAP_MS
                    && hasAction(TriggerPrefs.TRIGGER_VOLUME_DOWN)) {
                lastVolumeDownTap = 0;
                runMappedAction(TriggerPrefs.TRIGGER_VOLUME_DOWN);
                return true;
            }
            lastVolumeDownTap = now;
        } else if (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP) {
            if (now - lastVolumeDownTap <= BOTH_VOLUMES_MS
                    && hasAction(TriggerPrefs.TRIGGER_BOTH_VOLUMES)) {
                lastVolumeDownTap = 0;
                lastVolumeUpTap = 0;
                runMappedAction(TriggerPrefs.TRIGGER_BOTH_VOLUMES);
                return true;
            }
            if (now - lastVolumeUpTap <= DOUBLE_TAP_MS
                    && hasAction(TriggerPrefs.TRIGGER_VOLUME_UP)) {
                lastVolumeUpTap = 0;
                runMappedAction(TriggerPrefs.TRIGGER_VOLUME_UP);
                return true;
            }
            lastVolumeUpTap = now;
        }
        return false;
    }

    private boolean hasAction(String triggerKey) {
        return !TriggerPrefs.ACTION_NONE.equals(
                TriggerPrefs.getAction(this, triggerKey));
    }

    private void runMappedAction(String triggerKey) {
        if (!TriggerPrefs.isEnabled(this)) return;
        String action = TriggerPrefs.getAction(this, triggerKey);
        if (TriggerPrefs.ACTION_NONE.equals(action)) return;

        int outcome;
        try {
            outcome = executor.performAction(action);
        } catch (Exception e) {
            outcome = TriggerActionExecutor.OUTCOME_SILENT;
            FLog.w(TAG, "Hardware action failed: " + action, e);
        }
        FLog.d(TAG, "Trigger " + triggerKey + " -> " + action
                + " outcome=" + TriggerActionExecutor.outcomeName(outcome));
        TriggerActionExecutor.playOutcomeHaptic(this, triggerKey, outcome);
    }

    private boolean isDeviceLocked() {
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            return km != null && km.isDeviceLocked();
        } catch (Exception e) {
            return false;
        }
    }
}
