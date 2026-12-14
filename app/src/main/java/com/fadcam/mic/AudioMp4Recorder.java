package com.fadcam.mic;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaRecorder;
import android.os.SystemClock;

import com.fadcam.SharedPreferencesManager;

import com.fadcam.FLog;
import com.fadcam.media.FragmentedMp4MuxerWrapper;

import java.io.File;
import java.io.FileDescriptor;
import java.nio.ByteBuffer;

/**
 * Audio-only fragmented MP4 recorder.
 *
 * <p>This is the audio equivalent of the video pipeline: AAC samples are written into a
 * fragmented MP4 as they arrive, so a crash leaves a playable fMP4 rather than an
 * unfinalized MediaRecorder file. On a clean stop the shared muxer wrapper appends the
 * final moov atom in place, matching the video finalization path.</p>
 */
public final class AudioMp4Recorder {
    private static final String TAG = "AudioMp4Recorder";

    private final Context context;
    private final File outputFile;
    private final FileDescriptor outputFd;
    private final int sampleRate;
    private final int channelCount;
    private final int bitrate;

    private AudioRecord audioRecord;
    private MediaCodec encoder;
    private FragmentedMp4MuxerWrapper muxer;
    private Thread workerThread;

    private volatile boolean running;
    private volatile boolean paused;
    private volatile boolean eosReached;
    private volatile boolean muted;
    private long totalPcmFrames;
    private int muxerTrackIndex = -1;
    private boolean muxerStarted;

    public AudioMp4Recorder(Context context, File outputFile,
                            int sampleRate, int channelCount, int bitrate) {
        this(context, outputFile, null, sampleRate, channelCount, bitrate);
    }

    public AudioMp4Recorder(Context context, FileDescriptor outputFd,
                            int sampleRate, int channelCount, int bitrate) {
        this(context, null, outputFd, sampleRate, channelCount, bitrate);
    }

    private AudioMp4Recorder(Context context, File outputFile, FileDescriptor outputFd,
                             int sampleRate, int channelCount, int bitrate) {
        this.context = context.getApplicationContext();
        this.outputFile = outputFile;
        this.outputFd = outputFd;
        this.sampleRate = sampleRate;
        this.channelCount = channelCount;
        this.bitrate = bitrate;
    }

    public synchronized void start() throws Exception {
        if (running) return;
        MediaFormat format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount);
        format.setInteger(MediaFormat.KEY_AAC_PROFILE,
                MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        format.setInteger(MediaFormat.KEY_BIT_RATE, bitrate);
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 262144);
        try {
            format.setInteger(MediaFormat.KEY_PCM_ENCODING,
                    AudioFormat.ENCODING_PCM_16BIT);
        } catch (Exception ignored) {
        }

        encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        encoder.start();

        int channelConfig = channelCount == 2
                ? AudioFormat.CHANNEL_IN_STEREO : AudioFormat.CHANNEL_IN_MONO;
        int minBuffer = AudioRecord.getMinBufferSize(
                sampleRate, channelConfig, AudioFormat.ENCODING_PCM_16BIT);
        int bufferSize = Math.max(minBuffer * 2, sampleRate * channelCount);
        if (context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            throw new SecurityException("RECORD_AUDIO permission not granted");
        }
        AudioFormat recordFormat = new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(channelConfig)
                .build();
        audioRecord = new AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(recordFormat)
                .setBufferSizeInBytes(bufferSize)
                .build();
        if (audioRecord.getState() != AudioRecord.STATE_INITIALIZED) {
            throw new IllegalStateException("AudioRecord initialization failed");
        }
        routeToPreferredInput();

        muxer = outputFile != null
                ? new FragmentedMp4MuxerWrapper(outputFile.getAbsolutePath())
                : new FragmentedMp4MuxerWrapper(outputFd);
        muxer.setFeedsStreaming(false);

        running = true;
        paused = false;
        eosReached = false;
        totalPcmFrames = 0L;
        muxerTrackIndex = -1;
        muxerStarted = false;
        workerThread = new Thread(this::captureLoop, "MicAudioCapture");
        workerThread.start();
        FLog.i(TAG, "Audio fMP4 recorder started: "
                + (outputFile != null ? outputFile.getAbsolutePath() : "SAF"));
    }

    private void routeToPreferredInput() {
        try {
            SharedPreferencesManager prefs = SharedPreferencesManager.getInstance(context);
            if (!SharedPreferencesManager.AUDIO_INPUT_SOURCE_WIRED.equals(
                    prefs.getAudioInputSource())) {
                return;
            }
            android.media.AudioManager am = (android.media.AudioManager)
                    context.getSystemService(Context.AUDIO_SERVICE);
            if (am == null || audioRecord == null) return;
            android.media.AudioDeviceInfo[] devices = am.getDevices(
                    android.media.AudioManager.GET_DEVICES_INPUTS);
            if (devices == null) return;
            int wantedType = prefs.getAudioInputDeviceType();
            android.media.AudioDeviceInfo chosen = null;
            for (android.media.AudioDeviceInfo device : devices) {
                if (device != null && isExternalInput(device.getType())
                        && (wantedType == -1 || device.getType() == wantedType)) {
                    chosen = device;
                    break;
                }
            }
            if (chosen == null) {
                for (android.media.AudioDeviceInfo device : devices) {
                    if (device != null && isExternalInput(device.getType())) {
                        chosen = device;
                        break;
                    }
                }
            }
            if (chosen != null) {
                boolean routed = audioRecord.setPreferredDevice(chosen);
                FLog.i(TAG, "Preferred mic -> " + chosen.getProductName()
                        + ": " + (routed ? "OK" : "FAILED"));
            }
        } catch (Exception e) {
            FLog.w(TAG, "Preferred mic routing failed", e);
        }
    }

    private boolean isExternalInput(int type) {
        return type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET
                || type == android.media.AudioDeviceInfo.TYPE_USB_DEVICE
                || type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET
                || type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                || type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                || type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET;
    }

    public void setMuted(boolean value) {
        muted = value;
    }

    public void pause() {
        if (!running || paused) return;
        paused = true;
        try {
            if (audioRecord != null
                    && audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                audioRecord.stop();
            }
        } catch (Exception e) {
            FLog.w(TAG, "AudioRecord pause failed", e);
        }
    }

    public void resume() {
        if (!running || !paused) return;
        try {
            if (audioRecord != null) audioRecord.startRecording();
            paused = false;
        } catch (Exception e) {
            FLog.w(TAG, "AudioRecord resume failed", e);
        }
    }

    /** Stops capture, drains EOS, finalizes the fMP4, and returns success. */
    public boolean stop() {
        if (!running) return eosReached || (outputFile != null && outputFile.length() > 0L);
        running = false;
        paused = false;
        try {
            if (audioRecord != null
                    && audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                audioRecord.stop();
            }
        } catch (Exception ignored) {
        }
        try {
            if (workerThread != null) workerThread.join(5000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return eosReached;
    }

    public synchronized void release() {
        running = false;
        paused = false;
        try {
            if (audioRecord != null) audioRecord.release();
        } catch (Exception ignored) {
        }
        audioRecord = null;
        try {
            if (encoder != null) encoder.release();
        } catch (Exception ignored) {
        }
        encoder = null;
        try {
            if (muxer != null) muxer.release();
        } catch (Exception ignored) {
        }
        muxer = null;
    }

    private void captureLoop() {
        byte[] pcm = new byte[Math.max(8192, sampleRate * channelCount * 2)];
        try {
            audioRecord.startRecording();
            while (running) {
                if (paused) {
                    SystemClock.sleep(10L);
                    continue;
                }
                int read = audioRecord.read(pcm, 0, pcm.length);
                if (read > 0) {
                    if (muted) {
                        java.util.Arrays.fill(pcm, 0, read, (byte) 0);
                    }
                    feedEncoder(pcm, read);
                } else if (read < 0) {
                    FLog.w(TAG, "AudioRecord.read returned " + read);
                    SystemClock.sleep(10L);
                }
                drainEncoder(false);
            }
            try {
                if (audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop();
                }
            } catch (Exception ignored) {
            }
            queueEos();
            drainEncoder(true);
        } catch (Throwable t) {
            FLog.e(TAG, "Audio capture loop failed", t);
        } finally {
            try {
                if (!eosReached) {
                    queueEos();
                    drainEncoder(true);
                }
            } catch (Exception ignored) {
            }
            try {
                if (muxerStarted && muxer != null) {
                    muxer.stop();
                    FLog.i(TAG, "Audio fMP4 finalized");
                }
            } catch (Exception e) {
                FLog.w(TAG, "Audio muxer finalization failed", e);
            }
            release();
        }
    }

    private void feedEncoder(byte[] pcm, int length) {
        int offset = 0;
        while (offset < length && running && !paused) {
            int inputIndex;
            try {
                inputIndex = encoder.dequeueInputBuffer(10_000L);
            } catch (Exception e) {
                FLog.w(TAG, "Encoder input dequeue failed", e);
                return;
            }
            if (inputIndex < 0) {
                drainEncoder(false);
                continue;
            }
            ByteBuffer input = encoder.getInputBuffer(inputIndex);
            if (input == null) {
                encoder.releaseOutputBuffer(inputIndex, false);
                return;
            }
            input.clear();
            int copy = Math.min(input.remaining(), length - offset);
            input.put(pcm, offset, copy);
            long ptsUs = totalPcmFrames * 1_000_000L / sampleRate;
            try {
                encoder.queueInputBuffer(inputIndex, 0, copy, ptsUs, 0);
            } catch (Exception e) {
                FLog.w(TAG, "Encoder queue failed", e);
                return;
            }
            totalPcmFrames += Math.max(1, copy / (2 * channelCount));
            offset += copy;
        }
    }

    private void queueEos() {
        if (encoder == null) return;
        try {
            int inputIndex = encoder.dequeueInputBuffer(100_000L);
            if (inputIndex >= 0) {
                long ptsUs = totalPcmFrames * 1_000_000L / sampleRate;
                encoder.queueInputBuffer(inputIndex, 0, 0, ptsUs,
                        MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            }
        } catch (Exception e) {
            FLog.w(TAG, "Encoder EOS queue failed", e);
        }
    }

    private void drainEncoder(boolean untilEos) {
        if (encoder == null) return;
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        long deadline = untilEos ? SystemClock.elapsedRealtime() + 4000L : 0L;
        while (encoder != null) {
            int outputIndex;
            try {
                outputIndex = encoder.dequeueOutputBuffer(info,
                        untilEos ? 10_000L : 0L);
            } catch (Exception e) {
                FLog.w(TAG, "Encoder output dequeue failed", e);
                return;
            }
            if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!untilEos || SystemClock.elapsedRealtime() > deadline) return;
                continue;
            }
            if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                addMuxerTrack(encoder.getOutputFormat());
                continue;
            }
            if (outputIndex < 0) continue;
            ByteBuffer output = encoder.getOutputBuffer(outputIndex);
            if (output != null && info.size > 0
                    && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    && muxerStarted && muxerTrackIndex >= 0) {
                output.position(info.offset);
                output.limit(info.offset + info.size);
                try {
                    muxer.writeSampleData(muxerTrackIndex, output, info);
                } catch (Exception e) {
                    FLog.w(TAG, "Muxer write failed", e);
                }
            }
            boolean eos = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
            try {
                encoder.releaseOutputBuffer(outputIndex, false);
            } catch (Exception ignored) {
            }
            if (eos) {
                eosReached = true;
                return;
            }
        }
    }

    private void addMuxerTrack(MediaFormat outputFormat) {
        if (muxer == null || muxerStarted) return;
        try {
            muxerTrackIndex = muxer.addTrack(outputFormat);
            muxer.start();
            muxerStarted = true;
            FLog.i(TAG, "Audio track added at " + muxerTrackIndex);
        } catch (Exception e) {
            FLog.e(TAG, "Failed to add audio track", e);
        }
    }
}
