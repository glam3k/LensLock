package com.fadcam.mic.ui;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.fadcam.Constants;
import com.fadcam.MainActivity;
import com.fadcam.R;
import com.fadcam.SharedPreferencesManager;
import com.fadcam.mic.MicQuality;
import com.fadcam.mic.services.MicRecordingService;
import com.fadcam.ui.picker.OptionItem;
import com.fadcam.ui.picker.PickerBottomSheetFragment;
import com.fadcam.ui.components.ModeSwitcherComponent;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Locale;

/** Home screen for the audio-only recording mode. */
public class MicHomeFragment extends Fragment {
    private static final String TAG = "MicHomeFragment";

    private ModeSwitcherComponent modeSwitcher;
    private MaterialButton startStop;
    private MaterialButton pauseResume;
    private MaterialButton mute;
    private TextView qualityValue;
    private TextView inputValue;
    private TextView storageValue;
    private TextView timer;
    private TextView status;

    private BroadcastReceiver receiver;
    private boolean receiverRegistered;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private Runnable timerTick;

    private String state = MicRecordingService.STATE_NONE;
    private long baseElapsedMs;
    private long baseUptimeMs;
    private boolean muted;

    private final ActivityResultLauncher<String> micPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) startMic();
                    });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mic_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        startStop = view.findViewById(R.id.mic_start_stop);
        pauseResume = view.findViewById(R.id.mic_pause_resume);
        mute = view.findViewById(R.id.mic_mute);
        qualityValue = view.findViewById(R.id.value_mic_quality);
        inputValue = view.findViewById(R.id.value_mic_input);
        storageValue = view.findViewById(R.id.value_mic_storage);
        timer = view.findViewById(R.id.mic_timer);
        status = view.findViewById(R.id.mic_status);

        startStop.setOnClickListener(v -> {
            if (MicRecordingService.STATE_NONE.equals(state)) {
                if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                        == PackageManager.PERMISSION_GRANTED) {
                    startMic();
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
                }
            } else {
                sendAction(Constants.INTENT_ACTION_STOP_MIC_RECORDING, false);
            }
        });
        pauseResume.setOnClickListener(v -> {
            if (MicRecordingService.STATE_RECORDING.equals(state)) {
                sendAction(Constants.INTENT_ACTION_PAUSE_MIC_RECORDING, false);
            } else if (MicRecordingService.STATE_PAUSED.equals(state)) {
                sendAction(Constants.INTENT_ACTION_RESUME_MIC_RECORDING, false);
            }
        });
        mute.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), MicRecordingService.class)
                    .setAction(Constants.INTENT_ACTION_SET_MIC_MUTED)
                    .putExtra(Constants.EXTRA_MIC_MUTED, !muted);
            requireContext().startService(intent);
        });
        view.findViewById(R.id.row_mic_quality).setOnClickListener(v -> showQualityPicker());
        view.findViewById(R.id.row_mic_input).setOnClickListener(v -> {
            if (getActivity() != null) {
                com.fadcam.ui.OverlayNavUtil.show(getActivity(),
                        new com.fadcam.ui.AudioSettingsFragment(),
                        "AudioSettingsFragment");
            }
        });
        view.findViewById(R.id.row_mic_storage).setOnClickListener(v -> {
            if (getActivity() != null) {
                com.fadcam.ui.OverlayNavUtil.show(getActivity(),
                        new com.fadcam.ui.StorageSettingsFragment(),
                        "StorageSettingsFragment");
            }
        });
        view.findViewById(R.id.mic_menu_button).setOnClickListener(v -> {
            com.fadcam.ui.HomeSidebarFragment.newInstance()
                    .show(getParentFragmentManager(), "HomeSidebar");
        });
        getParentFragmentManager().setFragmentResultListener(
                "mic_quality_picker", this, (key, result) -> {
                    String id = result.getString(
                            PickerBottomSheetFragment.BUNDLE_SELECTED_ID);
                    if (id != null) {
                        SharedPreferencesManager.getInstance(requireContext()).setMicQuality(id);
                        refreshQualityButton();
        refreshMicInfo();
                    }
                });
        refreshQualityButton();
        view.findViewById(R.id.mic_open_records).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchFragment(1, true);
            }
        });

        modeSwitcher = new ModeSwitcherComponent(requireContext());
        modeSwitcher.setListener(new ModeSwitcherComponent.ModeSwitcherListener() {
            @Override
            public void onModeSelected(String mode) {
                SharedPreferencesManager.getInstance(requireContext()).setCurrentRecordingMode(mode);
                if (!Constants.MODE_FADMIC.equals(mode) && getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).forceRecreateFragment(0, getView());
                }
            }

            @Override
            public void onComingSoonRequested(String modeName) {
            }
        });
        modeSwitcher.initialize(view);
        modeSwitcher.setActiveMode(Constants.MODE_FADMIC);

        updateUi();
        queryState();
    }

    private void showQualityPicker() {
        ArrayList<OptionItem> items = new ArrayList<>();
        items.add(new OptionItem(MicQuality.VOICE,
                getString(R.string.mic_quality_voice)));
        items.add(new OptionItem(MicQuality.STANDARD,
                getString(R.string.mic_quality_standard)));
        items.add(new OptionItem(MicQuality.HIGH,
                getString(R.string.mic_quality_high)));
        PickerBottomSheetFragment.newInstance(
                        getString(R.string.mic_quality_title),
                        items,
                        SharedPreferencesManager.getInstance(requireContext()).getMicQuality(),
                        "mic_quality_picker",
                        getString(R.string.mic_quality_helper))
                .show(getParentFragmentManager(), "mic_quality_picker");
    }

    private void refreshQualityButton() {
        if (qualityValue == null || !isAdded()) return;
        String id = SharedPreferencesManager.getInstance(requireContext()).getMicQuality();
        int label;
        if (MicQuality.VOICE.equals(id)) label = R.string.mic_quality_voice;
        else if (MicQuality.HIGH.equals(id)) label = R.string.mic_quality_high;
        else label = R.string.mic_quality_standard;
        qualityValue.setText(label);
    }

    private void refreshMicInfo() {
        if (!isAdded()) return;
        SharedPreferencesManager prefs = SharedPreferencesManager.getInstance(requireContext());
        if (inputValue != null) {
            boolean wired = SharedPreferencesManager.AUDIO_INPUT_SOURCE_WIRED.equals(
                    prefs.getAudioInputSource());
            if (!wired) {
                inputValue.setText(R.string.setting_audio_input_source_status_default);
            } else {
                String name = prefs.getAudioInputDeviceName();
                inputValue.setText(name == null || name.isEmpty()
                        ? getString(R.string.audio_input_source_headphones_no_mic)
                        : name);
            }
        }
        if (storageValue != null) {
            if (!SharedPreferencesManager.STORAGE_MODE_CUSTOM.equals(prefs.getStorageMode())) {
                storageValue.setText(R.string.storage_value_internal);
            } else {
                String label = null;
                String uri = prefs.getCustomStorageUri();
                try {
                    if (uri != null) {
                        androidx.documentfile.provider.DocumentFile doc =
                                androidx.documentfile.provider.DocumentFile.fromTreeUri(
                                        requireContext(), android.net.Uri.parse(uri));
                        if (doc != null) label = doc.getName();
                    }
                } catch (Exception ignored) {
                }
                storageValue.setText(label == null ? "Custom" : ("Custom: " + label));
            }
        }
    }

    private void startMic() {
        sendAction(Constants.INTENT_ACTION_START_MIC_RECORDING, true);
    }

    private void sendAction(String action, boolean foreground) {
        Intent intent = new Intent(requireContext(), MicRecordingService.class).setAction(action);
        if (foreground) {
            ContextCompat.startForegroundService(requireContext(), intent);
        } else {
            requireContext().startService(intent);
        }
    }

    private void queryState() {
        sendAction(Constants.INTENT_ACTION_QUERY_MIC_RECORDING, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        if (receiver == null) {
            receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (intent == null || !Constants.ACTION_MIC_RECORDING_STATE.equals(intent.getAction())) {
                        return;
                    }
                    state = intent.getStringExtra(Constants.EXTRA_MIC_STATE);
                    if (state == null) state = MicRecordingService.STATE_NONE;
                    baseElapsedMs = intent.getLongExtra(Constants.EXTRA_MIC_ELAPSED_MS, 0L);
                    baseUptimeMs = SystemClock.elapsedRealtime();
                    muted = intent.getBooleanExtra(Constants.EXTRA_MIC_MUTED, false);
                    updateUi();
                }
            };
            ContextCompat.registerReceiver(requireContext(), receiver,
                    new IntentFilter(Constants.ACTION_MIC_RECORDING_STATE),
                    ContextCompat.RECEIVER_NOT_EXPORTED);
            receiverRegistered = true;
        }
        queryState();
        startTimerTicks();
    }

    @Override
    public void onStop() {
        stopTimerTicks();
        if (receiverRegistered && receiver != null) {
            try {
                requireContext().unregisterReceiver(receiver);
            } catch (Exception ignored) {
            }
            receiverRegistered = false;
            receiver = null;
        }
        super.onStop();
    }

    private void updateUi() {
        if (!isAdded() || startStop == null) return;
        boolean recording = MicRecordingService.STATE_RECORDING.equals(state);
        boolean paused = MicRecordingService.STATE_PAUSED.equals(state);
        boolean active = recording || paused;
        if (!active) {
            baseElapsedMs = 0L;
            baseUptimeMs = SystemClock.elapsedRealtime();
        }

        startStop.setText(active ? R.string.mic_stop : R.string.mic_start);
        startStop.setBackgroundResource(active
                ? com.fadcam.R.drawable.control_button_bg_red
                : com.fadcam.R.drawable.control_button_bg_green);
        pauseResume.setEnabled(active);
        pauseResume.setText(paused ? R.string.mic_resume : R.string.mic_pause);
        mute.setEnabled(active);
        mute.setText(muted ? R.string.mic_unmute : R.string.mic_mute);
        status.setText(paused ? R.string.mic_home_paused
                : (recording ? R.string.mic_home_recording : R.string.mic_home_idle));
        updateTimerText();
        refreshMicInfo();
    }

    private void startTimerTicks() {
        stopTimerTicks();
        timerTick = new Runnable() {
            @Override
            public void run() {
                updateTimerText();
                timerHandler.postDelayed(this, 500L);
            }
        };
        timerHandler.post(timerTick);
    }

    private void stopTimerTicks() {
        if (timerTick != null) timerHandler.removeCallbacks(timerTick);
        timerTick = null;
    }

    private void updateTimerText() {
        if (timer == null) return;
        long elapsed = baseElapsedMs;
        if (MicRecordingService.STATE_RECORDING.equals(state)) {
            elapsed += Math.max(0L, SystemClock.elapsedRealtime() - baseUptimeMs);
        }
        long seconds = elapsed / 1000L;
        timer.setText(String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60));
    }
}
