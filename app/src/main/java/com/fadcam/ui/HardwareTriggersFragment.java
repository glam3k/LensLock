package com.fadcam.ui;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.fadcam.R;
import com.fadcam.root.RootManager;
import com.fadcam.triggers.HardwareTriggerPrefs;
import com.fadcam.triggers.HardwareTriggerService;

import java.util.ArrayList;

/** Settings for global hardware triggers and their actions. */
public class HardwareTriggersFragment extends BaseFragment {

    private static final String RESULT_VOLUME_DOWN = "hw_trigger_volume_down";
    private static final String RESULT_VOLUME_UP = "hw_trigger_volume_up";
    private static final String RESULT_BOTH = "hw_trigger_both_volumes";
    private static final String RESULT_SCREEN_LOCK = "hw_trigger_screen_lock";

    private LensSwitch masterSwitch;
    private TextView accessibilityStatus;
    private TextView rootStatus;
    private TextView valueVolumeDown;
    private TextView valueVolumeUp;
    private TextView valueBoth;
    private TextView valueScreenLock;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings_hardware_triggers, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View back = view.findViewById(R.id.back_button);
        if (back != null) back.setOnClickListener(v -> OverlayNavUtil.dismiss(requireActivity()));

        masterSwitch = view.findViewById(R.id.switch_hardware_triggers);
        accessibilityStatus = view.findViewById(R.id.status_hardware_accessibility);
        rootStatus = view.findViewById(R.id.status_hardware_root);
        valueVolumeDown = view.findViewById(R.id.value_trigger_volume_down);
        valueVolumeUp = view.findViewById(R.id.value_trigger_volume_up);
        valueBoth = view.findViewById(R.id.value_trigger_both_volumes);
        valueScreenLock = view.findViewById(R.id.value_trigger_screen_lock);

        masterSwitch.setChecked(HardwareTriggerPrefs.isEnabled(requireContext()));
        View masterRow = view.findViewById(R.id.row_hardware_master);
        if (masterRow != null) masterRow.setOnClickListener(v -> masterSwitch.performClick());
        masterSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            HardwareTriggerPrefs.setEnabled(requireContext(), isChecked);
        });

        View accessibilityRow = view.findViewById(R.id.row_hardware_accessibility);
        if (accessibilityRow != null) {
            accessibilityRow.setOnClickListener(v ->
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }

        View rootRow = view.findViewById(R.id.row_hardware_root);
        if (rootRow != null) {
            rootRow.setOnClickListener(v -> checkRoot());
        }

        View rootSetupRow = view.findViewById(R.id.row_hardware_root_setup);
        if (rootSetupRow != null) {
            rootSetupRow.setOnClickListener(v -> runRootSetup());
        }

        bind(view, R.id.row_trigger_volume_down, RESULT_VOLUME_DOWN,
                R.string.hardware_trigger_volume_down_title);
        bind(view, R.id.row_trigger_volume_up, RESULT_VOLUME_UP,
                R.string.hardware_trigger_volume_up_title);
        bind(view, R.id.row_trigger_both_volumes, RESULT_BOTH,
                R.string.hardware_trigger_both_title);
        bind(view, R.id.row_trigger_screen_lock, RESULT_SCREEN_LOCK,
                R.string.hardware_trigger_screen_lock_title);

        listen(RESULT_VOLUME_DOWN, HardwareTriggerPrefs.TRIGGER_VOLUME_DOWN);
        listen(RESULT_VOLUME_UP, HardwareTriggerPrefs.TRIGGER_VOLUME_UP);
        listen(RESULT_BOTH, HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES);
        listen(RESULT_SCREEN_LOCK, HardwareTriggerPrefs.TRIGGER_SCREEN_LOCK);

        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void bind(View root, int rowId, String resultKey, int titleRes) {
        View row = root.findViewById(rowId);
        if (row == null) return;
        row.setOnClickListener(v -> showActionPicker(resultKey, getString(titleRes)));
    }

    private void listen(String resultKey, String prefKey) {
        getParentFragmentManager().setFragmentResultListener(resultKey, getViewLifecycleOwner(),
                (key, bundle) -> {
                    String action = bundle.getString(
                            com.fadcam.ui.picker.PickerBottomSheetFragment.BUNDLE_SELECTED_ID);
                    if (action != null) {
                        HardwareTriggerPrefs.setAction(requireContext(), prefKey, action);
                        refresh();
                    }
                });
    }

    private void showActionPicker(String resultKey, String triggerTitle) {
        ArrayList<com.fadcam.ui.picker.OptionItem> items = new ArrayList<>();
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_NONE,
                getString(R.string.hardware_trigger_action_none)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_START_RECORDING,
                getString(R.string.hardware_trigger_action_start_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_STOP_RECORDING,
                getString(R.string.hardware_trigger_action_stop_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_TOGGLE_RECORDING,
                getString(R.string.hardware_trigger_action_toggle_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_TAKE_PHOTO,
                getString(R.string.hardware_trigger_action_take_photo)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_SWITCH_CAMERA,
                getString(R.string.hardware_trigger_action_switch_camera)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_TOGGLE_TORCH,
                getString(R.string.hardware_trigger_action_toggle_torch)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_SCREENSHOT,
                getString(R.string.hardware_trigger_action_screenshot)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_LOCK_SCREEN,
                getString(R.string.hardware_trigger_action_lock_screen)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_OPEN_APP,
                getString(R.string.hardware_trigger_action_open_app)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_MUTE,
                getString(R.string.hardware_trigger_action_mute)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_UNMUTE,
                getString(R.string.hardware_trigger_action_unmute)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_TOGGLE_MUTE,
                getString(R.string.hardware_trigger_action_toggle_mute)));

        String current = currentActionForResult(resultKey);
        com.fadcam.ui.picker.PickerBottomSheetFragment sheet =
                com.fadcam.ui.picker.PickerBottomSheetFragment.newInstance(
                        triggerTitle, items, current, resultKey,
                        getString(R.string.hardware_triggers_section));
        sheet.show(getParentFragmentManager(), "hw_action_picker");
    }

    private String currentActionForResult(String resultKey) {
        switch (resultKey) {
            case RESULT_VOLUME_DOWN:
                return HardwareTriggerPrefs.getAction(requireContext(),
                        HardwareTriggerPrefs.TRIGGER_VOLUME_DOWN);
            case RESULT_VOLUME_UP:
                return HardwareTriggerPrefs.getAction(requireContext(),
                        HardwareTriggerPrefs.TRIGGER_VOLUME_UP);
            case RESULT_BOTH:
                return HardwareTriggerPrefs.getAction(requireContext(),
                        HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES);
            case RESULT_SCREEN_LOCK:
                return HardwareTriggerPrefs.getAction(requireContext(),
                        HardwareTriggerPrefs.TRIGGER_SCREEN_LOCK);
            default:
                return HardwareTriggerPrefs.ACTION_NONE;
        }
    }

    private void refresh() {
        if (masterSwitch != null) {
            masterSwitch.setChecked(HardwareTriggerPrefs.isEnabled(requireContext()));
        }
        if (accessibilityStatus != null) {
            boolean enabled = HardwareTriggerService.isServiceEnabled(requireContext());
            accessibilityStatus.setText(enabled
                    ? R.string.hardware_trigger_status_on
                    : R.string.hardware_trigger_status_off);
            accessibilityStatus.setTextColor(enabled ? 0xFF4CAF50 : 0xFFFFA726);
        }
        setValue(valueVolumeDown, HardwareTriggerPrefs.getAction(requireContext(),
                HardwareTriggerPrefs.TRIGGER_VOLUME_DOWN));
        setValue(valueVolumeUp, HardwareTriggerPrefs.getAction(requireContext(),
                HardwareTriggerPrefs.TRIGGER_VOLUME_UP));
        setValue(valueBoth, HardwareTriggerPrefs.getAction(requireContext(),
                HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES));
        setValue(valueScreenLock, HardwareTriggerPrefs.getAction(requireContext(),
                HardwareTriggerPrefs.TRIGGER_SCREEN_LOCK));
    }

    private void checkRoot() {
        if (rootStatus == null) return;
        rootStatus.setText(R.string.hardware_root_checking);
        rootStatus.setTextColor(0xFFFFA726);
        RootManager.getInstance(requireContext()).checkAsync((available, detail) -> {
            if (!isAdded() || getActivity() == null) return;
            requireActivity().runOnUiThread(() -> {
                if (rootStatus == null) return;
                rootStatus.setText(available
                        ? R.string.hardware_root_available
                        : R.string.hardware_root_unavailable);
                rootStatus.setTextColor(available ? 0xFF4CAF50 : 0xFFFF5252);
            });
        });
    }

    private void runRootSetup() {
        if (rootStatus == null) return;
        rootStatus.setText(R.string.hardware_root_setup_applying);
        rootStatus.setTextColor(0xFFFFA726);
        String pkg = requireContext().getPackageName();
        String triggerComponent = pkg + "/com.fadcam.triggers.HardwareTriggerService";
        String screenshotComponent = pkg + "/com.fadcam.service.FadRecScreenshotAccessibilityService";
        new Thread(() -> {
            RootManager root = RootManager.getInstance(requireContext());
            RootManager.Result triggers = root.enableAccessibilityService(triggerComponent);
            RootManager.Result screenshots = root.enableAccessibilityService(screenshotComponent);
            RootManager.Result perms = root.grantSetupPermissions(
                    pkg,
                    android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU);
            boolean ok = triggers.isSuccess() && screenshots.isSuccess()
                    && perms.stdout != null && perms.stdout.contains("ROOT_SETUP_OK");
            if (getActivity() == null) return;
            requireActivity().runOnUiThread(() -> {
                if (rootStatus == null) return;
                if (ok) {
                    rootStatus.setText(R.string.hardware_root_setup_done);
                    rootStatus.setTextColor(0xFF4CAF50);
                    if (masterSwitch != null) masterSwitch.setChecked(true);
                    HardwareTriggerPrefs.setEnabled(requireContext(), true);
                    refresh();
                } else {
                    rootStatus.setText(R.string.hardware_root_setup_failed);
                    rootStatus.setTextColor(0xFFFF5252);
                }
            });
        }, "root-setup").start();
    }

    private void setValue(TextView view, String action) {
        if (view == null) return;
        view.setText(actionLabel(action));
        view.setTextColor(HardwareTriggerPrefs.ACTION_NONE.equals(action)
                ? 0xFF8B949E : 0xFF4CAF50);
    }

    private String actionLabel(String action) {
        if (action == null) return getString(R.string.hardware_trigger_action_none);
        switch (action) {
            case HardwareTriggerPrefs.ACTION_START_RECORDING:
                return getString(R.string.hardware_trigger_action_start_recording);
            case HardwareTriggerPrefs.ACTION_STOP_RECORDING:
                return getString(R.string.hardware_trigger_action_stop_recording);
            case HardwareTriggerPrefs.ACTION_TOGGLE_RECORDING:
                return getString(R.string.hardware_trigger_action_toggle_recording);
            case HardwareTriggerPrefs.ACTION_TAKE_PHOTO:
                return getString(R.string.hardware_trigger_action_take_photo);
            case HardwareTriggerPrefs.ACTION_SWITCH_CAMERA:
                return getString(R.string.hardware_trigger_action_switch_camera);
            case HardwareTriggerPrefs.ACTION_TOGGLE_TORCH:
                return getString(R.string.hardware_trigger_action_toggle_torch);
            case HardwareTriggerPrefs.ACTION_SCREENSHOT:
                return getString(R.string.hardware_trigger_action_screenshot);
            case HardwareTriggerPrefs.ACTION_LOCK_SCREEN:
                return getString(R.string.hardware_trigger_action_lock_screen);
            case HardwareTriggerPrefs.ACTION_OPEN_APP:
                return getString(R.string.hardware_trigger_action_open_app);
            case HardwareTriggerPrefs.ACTION_MUTE:
                return getString(R.string.hardware_trigger_action_mute);
            case HardwareTriggerPrefs.ACTION_UNMUTE:
                return getString(R.string.hardware_trigger_action_unmute);
            case HardwareTriggerPrefs.ACTION_TOGGLE_MUTE:
                return getString(R.string.hardware_trigger_action_toggle_mute);
            default:
                return getString(R.string.hardware_trigger_action_none);
        }
    }
}
