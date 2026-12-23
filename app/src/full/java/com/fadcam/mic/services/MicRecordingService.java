package com.fadcam.mic.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.documentfile.provider.DocumentFile;

import com.fadcam.Constants;
import com.fadcam.FLog;
import com.fadcam.MainActivity;
import com.fadcam.R;
import com.fadcam.SharedPreferencesManager;
import com.fadcam.mic.AudioMp4Recorder;
import com.fadcam.mic.MicRecordingState;
import com.fadcam.mic.MicQuality;
import com.fadcam.utils.RecordingStoragePaths;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Audio-only recorder. Deliberately separate from the camera pipeline: MediaRecorder
 * writes an AAC/MP4 audio file and nothing else is involved.
 */
public class MicRecordingService extends Service {
    private static final String TAG = "MicRecordingService";
    private static final int NOTIFICATION_ID = 3;
    private static final String CHANNEL_ID = "MicRecordingChannel";
    public static final String STATE_NONE = "NONE";
    public static final String STATE_RECORDING = "RECORDING";
    public static final String STATE_PAUSED = "PAUSED";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private HandlerThread workerThread;
    private Handler workerHandler;
    private SharedPreferencesManager prefs;

    private AudioMp4Recorder audioRecorder;
    private File outputFile;
    private DocumentFile safDocument;
    private ParcelFileDescriptor safPfd;
    private String outputUriString;
    private String state = STATE_NONE;
    private long startedAtElapsed;
    private long pausedAtElapsed;
    private long totalPausedMs;
    private PowerManager.WakeLock wakeLock;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = SharedPreferencesManager.getInstance(this);
        workerThread = new HandlerThread("MicRecordingWorker");
        workerThread.start();
        workerHandler = new Handler(workerThread.getLooper());
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (action == null) return START_NOT_STICKY;
        switch (action) {
            case Constants.INTENT_ACTION_START_MIC_RECORDING:
                startMic();
                break;
            case Constants.INTENT_ACTION_STOP_MIC_RECORDING:
                stopMic();
                break;
            case Constants.INTENT_ACTION_PAUSE_MIC_RECORDING:
                pauseMic();
                break;
            case Constants.INTENT_ACTION_RESUME_MIC_RECORDING:
                resumeMic();
                break;
            case Constants.INTENT_ACTION_QUERY_MIC_RECORDING:
                broadcastState();
                if (STATE_NONE.equals(state)) stopSelf();
                break;
            case Constants.INTENT_ACTION_SET_MIC_MUTED:
                setMicMuted(intent.getBooleanExtra(Constants.EXTRA_MIC_MUTED, false));
                break;
            default:
                break;
        }
        return START_NOT_STICKY;
    }

    private void startMic() {
        if (audioRecorder != null) return;
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            FLog.w(TAG, "RECORD_AUDIO not granted");
            state = STATE_NONE;
            broadcastState();
            stopSelf();
            return;
        }
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String baseName = Constants.RECORDING_FILE_PREFIX_FADMIC + timestamp
                + "." + Constants.RECORDING_FILE_EXTENSION;
        outputFile = null;
        outputUriString = null;
        safDocument = null;
        safPfd = null;

        if (SharedPreferencesManager.STORAGE_MODE_CUSTOM.equals(prefs.getStorageMode())) {
            try {
                DocumentFile dir = RecordingStoragePaths.getSafCategoryDir(
                        this, prefs.getCustomStorageUri(),
                        RecordingStoragePaths.Category.MIC, true);
                if (dir != null) {
                    DocumentFile doc = dir.createFile("video/mp4", baseName);
                    if (doc != null) {
                        ParcelFileDescriptor pfd = getContentResolver()
                                .openFileDescriptor(doc.getUri(), "w");
                        if (pfd != null) {
                            safDocument = doc;
                            safPfd = pfd;
                            outputUriString = doc.getUri().toString();
                        } else {
                            doc.delete();
                        }
                    }
                }
            } catch (Exception e) {
                FLog.w(TAG, "SAF mic output unavailable; falling back to internal", e);
            }
        }

        if (outputUriString == null) {
            File dir = RecordingStoragePaths.getInternalCategoryDir(
                    this, RecordingStoragePaths.Category.MIC, true);
            if (dir == null) {
                FLog.e(TAG, "Could not create Mic directory");
                stopSelf();
                return;
            }
            outputFile = new File(dir, baseName);
            outputUriString = Uri.fromFile(outputFile).toString();
        }

        startForegroundNow();
        acquireWakeLock();
        final File fileForRecorder = outputFile;
        final ParcelFileDescriptor pfdForRecorder = safPfd;
        final String uriForLog = outputUriString;
        workerHandler.post(() -> {
            try {
                MicQuality quality = MicQuality.fromId(prefs.getMicQuality());
                audioRecorder = fileForRecorder != null
                        ? new AudioMp4Recorder(
                            this, fileForRecorder,
                            quality.sampleRate,
                            quality.channels,
                            quality.bitrate)
                        : new AudioMp4Recorder(
                            this, pfdForRecorder.getFileDescriptor(),
                            quality.sampleRate,
                            quality.channels,
                            quality.bitrate);
                audioRecorder.setMuted(MicRecordingState.isMuted());
                audioRecorder.start();
                startedAtElapsed = SystemClock.elapsedRealtime();
                pausedAtElapsed = 0L;
                totalPausedMs = 0L;
                state = STATE_RECORDING;
                MicRecordingState.set(MicRecordingState.RECORDING);
                com.fadcam.haptics.RecordingHapticPulse.start(getApplicationContext(),
                        com.fadcam.haptics.RecordingPulsePrefs.Profile.AUDIO);
                mainHandler.post(() -> {
                    updateNotification();
                    broadcastState();
                });
                FLog.i(TAG, "Mic fMP4 recording started: " + uriForLog);
            } catch (Exception e) {
                FLog.e(TAG, "Failed to start mic recording", e);
                releaseRecorder();
                deleteEmptyOutput();
                closeSafOutput(true);
                state = STATE_NONE;
                MicRecordingState.set(MicRecordingState.NONE);
                mainHandler.post(() -> {
                    stopForegroundCompat();
                    stopSelf();
                    broadcastState();
                });
            }
        });
    }

    private void pauseMic() {
        if (audioRecorder == null || !STATE_RECORDING.equals(state)) return;
        workerHandler.post(() -> {
            try {
                audioRecorder.pause();
                pausedAtElapsed = SystemClock.elapsedRealtime();
                state = STATE_PAUSED;
                MicRecordingState.set(MicRecordingState.PAUSED);
                com.fadcam.haptics.RecordingHapticPulse.pause(
                        com.fadcam.haptics.RecordingPulsePrefs.Profile.AUDIO);
                mainHandler.post(() -> {
                    updateNotification();
                    broadcastState();
                });
            } catch (Exception e) {
                FLog.w(TAG, "Mic pause failed", e);
            }
        });
    }

    private void resumeMic() {
        if (audioRecorder == null || !STATE_PAUSED.equals(state)) return;
        workerHandler.post(() -> {
            try {
                audioRecorder.resume();
                if (pausedAtElapsed > 0L) {
                    totalPausedMs += SystemClock.elapsedRealtime() - pausedAtElapsed;
                    pausedAtElapsed = 0L;
                }
                state = STATE_RECORDING;
                MicRecordingState.set(MicRecordingState.RECORDING);
                com.fadcam.haptics.RecordingHapticPulse.start(getApplicationContext(),
                        com.fadcam.haptics.RecordingPulsePrefs.Profile.AUDIO);
                mainHandler.post(() -> {
                    updateNotification();
                    broadcastState();
                });
            } catch (Exception e) {
                FLog.w(TAG, "Mic resume failed", e);
            }
        });
    }

    private void stopMic() {
        if (audioRecorder == null && outputFile == null && safDocument == null) {
            stopSelf();
            return;
        }
        workerHandler.post(() -> {
            String finishedUri = outputUriString;
            boolean success = false;
            try {
                if (audioRecorder != null) {
                    success = audioRecorder.stop();
                }
            } catch (Exception e) {
                FLog.w(TAG, "Mic stop failed (recording may be too short)", e);
            } finally {
                releaseRecorder();
            }
            if (!success) {
                deleteEmptyOutput();
                closeSafOutput(true);
                finishedUri = null;
            } else {
                closeSafOutput(false);
            }
            final String finalUri = finishedUri;
            final boolean finalSuccess = success;
            mainHandler.post(() -> {
                state = STATE_NONE;
                MicRecordingState.set(MicRecordingState.NONE);
                com.fadcam.haptics.RecordingHapticPulse.stop(
                        com.fadcam.haptics.RecordingPulsePrefs.Profile.AUDIO);
                MicRecordingState.setMuted(false);
                releaseWakeLock();
                stopForegroundCompat();
                if (finalSuccess && finalUri != null) {
                    Intent done = new Intent(Constants.ACTION_RECORDING_COMPLETE);
                    done.putExtra(Constants.EXTRA_RECORDING_SUCCESS, true);
                    done.putExtra(Constants.EXTRA_RECORDING_URI_STRING, finalUri);
                    done.setPackage(getPackageName());
                    sendBroadcast(done);
                }
                broadcastState();
                stopSelf();
            });
        });
    }

    private void closeSafOutput(boolean deleteDocument) {
        try {
            if (safPfd != null) safPfd.close();
        } catch (Exception ignored) {
        }
        safPfd = null;
        if (deleteDocument) {
            try {
                if (safDocument != null) safDocument.delete();
            } catch (Exception ignored) {
            }
        }
        safDocument = null;
    }

    private void broadcastState() {
        Intent intent = new Intent(Constants.ACTION_MIC_RECORDING_STATE);
        intent.putExtra(Constants.EXTRA_MIC_STATE, state);
        intent.putExtra(Constants.EXTRA_MIC_ELAPSED_MS, elapsedMs());
        intent.putExtra(Constants.EXTRA_MIC_MUTED, MicRecordingState.isMuted());
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }
    private void setMicMuted(boolean muted) {
        MicRecordingState.setMuted(muted);
        if (audioRecorder != null) audioRecorder.setMuted(muted);
        updateNotification();
        broadcastState();
    }


    private long elapsedMs() {
        if (startedAtElapsed <= 0L) return 0L;
        long now = pausedAtElapsed > 0L ? pausedAtElapsed : SystemClock.elapsedRealtime();
        return Math.max(0L, now - startedAtElapsed - totalPausedMs);
    }

    private void startForegroundNow() {
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stop = new Intent(this, MicRecordingService.class)
                .setAction(Constants.INTENT_ACTION_STOP_MIC_RECORDING);
        PendingIntent stopPending = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        boolean paused = STATE_PAUSED.equals(state);
        Intent pauseResume = new Intent(this, MicRecordingService.class)
                .setAction(paused
                        ? Constants.INTENT_ACTION_RESUME_MIC_RECORDING
                        : Constants.INTENT_ACTION_PAUSE_MIC_RECORDING);
        PendingIntent pauseResumePending = PendingIntent.getService(this,
                paused ? 3 : 2, pauseResume,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        boolean muted = MicRecordingState.isMuted();
        Intent muteIntent = new Intent(this, MicRecordingService.class)
                .setAction(Constants.INTENT_ACTION_SET_MIC_MUTED)
                .putExtra(Constants.EXTRA_MIC_MUTED, !muted);
        PendingIntent mutePending = PendingIntent.getService(this, 4, muteIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_mic)
                .setContentTitle(getString(R.string.mic_recording_notification_title))
                .setContentText(getString(paused
                        ? R.string.mic_recording_notification_paused
                        : R.string.mic_recording_notification_recording))
                .setContentIntent(content)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(paused ? R.drawable.ic_notification_play
                                : R.drawable.ic_notification_pause,
                        getString(paused ? R.string.mic_resume : R.string.mic_pause),
                        pauseResumePending)
                .addAction(R.drawable.ic_mic,
                        getString(muted ? R.string.mic_unmute : R.string.mic_mute),
                        mutePending)
                .addAction(R.drawable.ic_notification_stop,
                        getString(R.string.notification_action_stop), stopPending)
                .build();
    }

    private void updateNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIFICATION_ID, buildNotification());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                getString(R.string.mic_recording_channel), NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.mic_recording_channel_description));
        nm.createNotificationChannel(channel);
    }

    private void acquireWakeLock() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm == null) return;
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,
                    "LensLock:MicRecording");
            wakeLock.setReferenceCounted(false);
            wakeLock.acquire(4 * 60 * 60 * 1000L);
        } catch (Exception ignored) {
        }
    }

    private void releaseWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        } catch (Exception ignored) {
        }
        wakeLock = null;
    }

    private void releaseRecorder() {
        try {
            if (audioRecorder != null) audioRecorder.release();
        } catch (Exception ignored) {
        }
        audioRecorder = null;
    }

    private void deleteEmptyOutput() {
        try {
            if (outputFile != null && outputFile.exists()
                    && outputFile.length() == 0L) {
                //noinspection ResultOfMethodCallIgnored
                outputFile.delete();
            }
        } catch (Exception ignored) {
        }
    }

    private void stopForegroundCompat() {
        try {
            com.fadcam.Utils.stopForegroundCompat(this, true);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onDestroy() {
        if (STATE_NONE.equals(state)) {
            MicRecordingState.set(MicRecordingState.NONE);
        }
        com.fadcam.haptics.RecordingHapticPulse.stop(
                com.fadcam.haptics.RecordingPulsePrefs.Profile.AUDIO);
        releaseRecorder();
        closeSafOutput(false);
        releaseWakeLock();
        if (workerThread != null) workerThread.quitSafely();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
