package com.fadcam.triggers;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ComponentName;
import android.content.ComponentName;
import android.provider.Settings;
import android.os.Build;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.accessibilityservice.AccessibilityServiceInfo;

import com.fadcam.CameraSwitchActivity;
import com.fadcam.Constants;
import com.fadcam.FLog;
import com.fadcam.MainActivity;
import com.fadcam.PhotoCaptureActivity;
import com.fadcam.RecordingStartActivity;
import com.fadcam.RecordingStopActivity;
import com.fadcam.RecordingToggleActivity;
import com.fadcam.SharedPreferencesManager;
import com.fadcam.services.RecordingService;
import com.fadcam.ScreenShotCaptureActivity;
import com.fadcam.TorchToggleActivity;
import com.fadcam.service.FadRecScreenshotAccessibilityService;

/**
 * Optional global hardware triggers. Only volume keys and screen-off events are
 * delivered by Android accessibility; the physical power key is system-reserved.
 */
public class HardwareTriggerService extends AccessibilityService {

    private static final String TAG = "HardwareTriggerService";
    private static final long DOUBLE_TAP_MS = 420L;
    private static final long BOTH_VOLUMES_MS = 240L;

    private long lastVolumeDownTap = 0L;
    private long lastVolumeUpTap = 0L;
    private boolean screenReceiverRegistered = false;

    private final BroadcastReceiver screenOffReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                runMappedAction(HardwareTriggerPrefs.TRIGGER_SCREEN_LOCK);
            }
        }
    };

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
        registerScreenReceiver();
        FLog.d(TAG, "Global hardware triggers connected");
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
                || !HardwareTriggerPrefs.isEnabled(this)) {
            return false;
        }

        long now = SystemClock.uptimeMillis();
        if (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (now - lastVolumeUpTap <= BOTH_VOLUMES_MS
                    && hasAction(HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES)) {
                lastVolumeDownTap = 0;
                lastVolumeUpTap = 0;
                runMappedAction(HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES);
                return true;
            }
            if (now - lastVolumeDownTap <= DOUBLE_TAP_MS
                    && hasAction(HardwareTriggerPrefs.TRIGGER_VOLUME_DOWN)) {
                lastVolumeDownTap = 0;
                runMappedAction(HardwareTriggerPrefs.TRIGGER_VOLUME_DOWN);
                return true;
            }
            lastVolumeDownTap = now;
        } else if (event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP) {
            if (now - lastVolumeDownTap <= BOTH_VOLUMES_MS
                    && hasAction(HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES)) {
                lastVolumeDownTap = 0;
                lastVolumeUpTap = 0;
                runMappedAction(HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES);
                return true;
            }
            if (now - lastVolumeUpTap <= DOUBLE_TAP_MS
                    && hasAction(HardwareTriggerPrefs.TRIGGER_VOLUME_UP)) {
                lastVolumeUpTap = 0;
                runMappedAction(HardwareTriggerPrefs.TRIGGER_VOLUME_UP);
                return true;
            }
            lastVolumeUpTap = now;
        }
        return false;
    }

    private boolean hasAction(String triggerKey) {
        return !HardwareTriggerPrefs.ACTION_NONE.equals(
                HardwareTriggerPrefs.getAction(this, triggerKey));
    }

    private void runMappedAction(String triggerKey) {
        if (!HardwareTriggerPrefs.isEnabled(this)) return;
        String action = HardwareTriggerPrefs.getAction(this, triggerKey);
        if (HardwareTriggerPrefs.ACTION_NONE.equals(action)) return;

        FLog.d(TAG, "Trigger " + triggerKey + " -> " + action);
        try {
            switch (action) {
                case HardwareTriggerPrefs.ACTION_START_RECORDING:
                    if (isMicMode()) {
                        startMicService(Constants.INTENT_ACTION_START_MIC_RECORDING);
                    } else {
                        launch(RecordingStartActivity.class);
                    }
                    break;
                case HardwareTriggerPrefs.ACTION_STOP_RECORDING:
                    if (isMicMode()) {
                        startMicService(Constants.INTENT_ACTION_STOP_MIC_RECORDING);
                    } else {
                        launch(RecordingStopActivity.class);
                    }
                    break;
                case HardwareTriggerPrefs.ACTION_TOGGLE_RECORDING:
                    if (isMicMode()) {
                        startMicService(com.fadcam.mic.MicRecordingState.isActive()
                                ? Constants.INTENT_ACTION_STOP_MIC_RECORDING
                                : Constants.INTENT_ACTION_START_MIC_RECORDING);
                    } else {
                        launch(RecordingToggleActivity.class);
                    }
                    break;
                case HardwareTriggerPrefs.ACTION_TAKE_PHOTO:
                    launch(PhotoCaptureActivity.class);
                    break;
                case HardwareTriggerPrefs.ACTION_SWITCH_CAMERA:
                    launch(CameraSwitchActivity.class);
                    break;
                case HardwareTriggerPrefs.ACTION_TOGGLE_TORCH:
                    launch(TorchToggleActivity.class);
                    break;
                case HardwareTriggerPrefs.ACTION_SCREENSHOT:
                    if (FadRecScreenshotAccessibilityService.isServiceEnabled(this)) {
                        Intent shot = new Intent(Constants.ACTION_TRIGGER_FADREC_SCREENSHOT);
                        shot.setPackage(getPackageName());
                        sendBroadcast(shot);
                    } else {
                        FLog.w(TAG, "Screenshot trigger ignored: screenshot access is off");
                    }
                    break;
                case HardwareTriggerPrefs.ACTION_LOCK_SCREEN:
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
                    }
                    break;
                case HardwareTriggerPrefs.ACTION_OPEN_APP:
                    launch(MainActivity.class);
                    break;
                case HardwareTriggerPrefs.ACTION_MUTE:
                    setMuted(true);
                    break;
                case HardwareTriggerPrefs.ACTION_UNMUTE:
                    setMuted(false);
                    break;
                case HardwareTriggerPrefs.ACTION_TOGGLE_MUTE:
                    SharedPreferencesManager spm = SharedPreferencesManager.getInstance(this);
                    boolean screenMode = Constants.MODE_FADREC.equals(spm.getCurrentRecordingMode());
                    boolean next = isMicMode()
                            ? !com.fadcam.mic.MicRecordingState.isMuted()
                            : !(screenMode ? spm.isScreenRecordingMuted() : spm.isAudioMuted());
                    setMuted(next);
                    break;
                default:
                    break;
            }
        } catch (Exception e) {
            FLog.w(TAG, "Hardware action failed: " + action, e);
        }
    }

    private boolean isMicMode() {
        return Constants.MODE_FADMIC.equals(
                SharedPreferencesManager.getInstance(this).getCurrentRecordingMode());
    }

    private void startMicService(String action) {
        Intent intent = new Intent(action);
        intent.setComponent(new ComponentName(getPackageName(),
                "com.fadcam.mic.services.MicRecordingService"));
        try {
            if (Constants.INTENT_ACTION_START_MIC_RECORDING.equals(action)
                    && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
        } catch (Exception e) {
            FLog.w(TAG, "Mic hardware trigger failed: " + action, e);
        }
    }

    private void launch(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    private void setMuted(boolean muted) {
        SharedPreferencesManager spm = SharedPreferencesManager.getInstance(this);
        if (isMicMode()) {
            com.fadcam.mic.MicRecordingState.setMuted(muted);
            if (com.fadcam.mic.MicRecordingState.isActive()) {
                Intent micMute = new Intent(Constants.INTENT_ACTION_SET_MIC_MUTED);
                micMute.setComponent(new ComponentName(getPackageName(),
                        "com.fadcam.mic.services.MicRecordingService"));
                micMute.putExtra(Constants.EXTRA_MIC_MUTED, muted);
                try {
                    startService(micMute);
                } catch (Exception e) {
                    FLog.w(TAG, "Mic mute dispatch failed", e);
                }
            }
            return;
        }
        if (Constants.MODE_FADREC.equals(spm.getCurrentRecordingMode())) {
            spm.setScreenRecordingMuted(muted);
            Intent intent = new Intent(Constants.INTENT_ACTION_SET_SCREEN_RECORDING_MUTE);
            intent.setComponent(new ComponentName(getPackageName(),
                    "com.fadcam.fadrec.services.ScreenRecordingService"));
            intent.putExtra(Constants.EXTRA_SCREEN_RECORDING_MUTED, muted);
            try {
                startService(intent);
            } catch (Exception e) {
                FLog.w(TAG, "Screen recording mute dispatch failed", e);
            }
        } else {
            spm.setAudioMuted(muted);
            Intent intent = new Intent(Constants.INTENT_ACTION_SET_AUDIO_MUTED);
            intent.setClass(this, RecordingService.class);
            intent.putExtra(Constants.EXTRA_AUDIO_MUTED, muted);
            startService(intent);
        }
    }

    private void registerScreenReceiver() {
        if (screenReceiverRegistered) return;
        try {
            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(screenOffReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                registerReceiver(screenOffReceiver, filter);
            }
            screenReceiverRegistered = true;
        } catch (Exception e) {
            FLog.w(TAG, "Could not register screen receiver", e);
        }
    }

    @Override
    public void onDestroy() {
        if (screenReceiverRegistered) {
            try {
                unregisterReceiver(screenOffReceiver);
            } catch (Exception ignored) {
            }
            screenReceiverRegistered = false;
        }
        super.onDestroy();
    }
}
