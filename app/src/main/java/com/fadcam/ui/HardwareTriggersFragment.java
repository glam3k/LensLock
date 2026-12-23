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
import com.fadcam.haptics.HapticFeedbackPlayer;
import com.fadcam.triggers.HardwareTriggerPrefs;
import com.fadcam.triggers.HardwareTriggerService;

import java.util.ArrayList;

/** Settings for Triggers: volume-key mappings, external broadcast API and end-state haptics. */
public class HardwareTriggersFragment extends BaseFragment {

    private static final String RESULT_VOLUME_DOWN = "hw_trigger_volume_down";
    private static final String RESULT_VOLUME_UP = "hw_trigger_volume_up";
    private static final String RESULT_BOTH = "hw_trigger_both_volumes";

    private static final String RESULT_HAPTIC_VOLUME_DOWN = "hw_haptic_volume_down";
    private static final String RESULT_HAPTIC_VOLUME_UP = "hw_haptic_volume_up";
    private static final String RESULT_HAPTIC_BOTH = "hw_haptic_both_volumes";

    private static final String RESULT_HAPTIC2_VOLUME_DOWN = "hw_haptic2_volume_down";
    private static final String RESULT_HAPTIC2_VOLUME_UP = "hw_haptic2_volume_up";
    private static final String RESULT_HAPTIC2_BOTH = "hw_haptic2_both_volumes";

    private static final String RESULT_EXT_HAPTIC_RECORDING = "hw_ext_haptic_recording";
    private static final String RESULT_EXT_HAPTIC_IDLE = "hw_ext_haptic_idle";
    private static final String RESULT_EXT_HAPTIC_CAMERA_BACK = "hw_ext_haptic_camera_back";
    private static final String RESULT_EXT_HAPTIC_CAMERA_FRONT = "hw_ext_haptic_camera_front";
    private static final String RESULT_EXT_HAPTIC_MUTED = "hw_ext_haptic_muted";
    private static final String RESULT_EXT_HAPTIC_UNMUTED = "hw_ext_haptic_unmuted";
    private static final String RESULT_EXT_HAPTIC_GENERIC = "hw_ext_haptic_generic";

    private static final String[] EXT_HAPTIC_RESULT_KEYS = {
            RESULT_EXT_HAPTIC_RECORDING, RESULT_EXT_HAPTIC_IDLE,
            RESULT_EXT_HAPTIC_CAMERA_BACK, RESULT_EXT_HAPTIC_CAMERA_FRONT,
            RESULT_EXT_HAPTIC_MUTED, RESULT_EXT_HAPTIC_UNMUTED,
            RESULT_EXT_HAPTIC_GENERIC
    };
    private static final String[] EXT_HAPTIC_SLOTS = {
            HardwareTriggerPrefs.SLOT_RECORDING, HardwareTriggerPrefs.SLOT_IDLE,
            HardwareTriggerPrefs.SLOT_CAMERA_BACK, HardwareTriggerPrefs.SLOT_CAMERA_FRONT,
            HardwareTriggerPrefs.SLOT_MUTED, HardwareTriggerPrefs.SLOT_UNMUTED,
            HardwareTriggerPrefs.SLOT_GENERIC
    };
    private static final int[] EXT_HAPTIC_ROW_IDS = {
            R.id.row_ext_haptic_recording, R.id.row_ext_haptic_idle,
            R.id.row_ext_haptic_camera_back, R.id.row_ext_haptic_camera_front,
            R.id.row_ext_haptic_muted, R.id.row_ext_haptic_unmuted,
            R.id.row_ext_haptic_generic
    };
    private static final int[] EXT_HAPTIC_LABEL_IDS = {
            R.id.label_ext_haptic_recording, R.id.label_ext_haptic_idle,
            R.id.label_ext_haptic_camera_back, R.id.label_ext_haptic_camera_front,
            R.id.label_ext_haptic_muted, R.id.label_ext_haptic_unmuted,
            R.id.label_ext_haptic_generic
    };
    private static final int[] EXT_HAPTIC_VALUE_IDS = {
            R.id.value_ext_haptic_recording, R.id.value_ext_haptic_idle,
            R.id.value_ext_haptic_camera_back, R.id.value_ext_haptic_camera_front,
            R.id.value_ext_haptic_muted, R.id.value_ext_haptic_unmuted,
            R.id.value_ext_haptic_generic
    };

    private static final String[] TRIGGER_KEYS = {
            HardwareTriggerPrefs.TRIGGER_VOLUME_DOWN,
            HardwareTriggerPrefs.TRIGGER_VOLUME_UP,
            HardwareTriggerPrefs.TRIGGER_BOTH_VOLUMES
    };
    private static final int[] TRIGGER_TITLE_RES = {
            R.string.hardware_trigger_volume_down_title,
            R.string.hardware_trigger_volume_up_title,
            R.string.hardware_trigger_both_title
    };
    private static final int[] TRIGGER_ROW_IDS = {
            R.id.row_trigger_volume_down,
            R.id.row_trigger_volume_up,
            R.id.row_trigger_both_volumes
    };
    private static final int[] TRIGGER_VALUE_IDS = {
            R.id.value_trigger_volume_down,
            R.id.value_trigger_volume_up,
            R.id.value_trigger_both_volumes
    };
    private static final String[] ACTION_RESULT_KEYS = {
            RESULT_VOLUME_DOWN, RESULT_VOLUME_UP, RESULT_BOTH
    };
    private static final String[] HAPTIC_PRIMARY_RESULT_KEYS = {
            RESULT_HAPTIC_VOLUME_DOWN, RESULT_HAPTIC_VOLUME_UP,
            RESULT_HAPTIC_BOTH
    };
    private static final String[] HAPTIC_SECONDARY_RESULT_KEYS = {
            RESULT_HAPTIC2_VOLUME_DOWN, RESULT_HAPTIC2_VOLUME_UP,
            RESULT_HAPTIC2_BOTH
    };
    private static final int[] HAPTIC_PRIMARY_ROW_IDS = {
            R.id.row_haptic_volume_down, R.id.row_haptic_volume_up,
            R.id.row_haptic_both_volumes
    };
    private static final int[] HAPTIC_SECONDARY_ROW_IDS = {
            R.id.row_haptic2_volume_down, R.id.row_haptic2_volume_up,
            R.id.row_haptic2_both_volumes
    };
    private static final int[] HAPTIC_PRIMARY_LABEL_IDS = {
            R.id.label_haptic_volume_down, R.id.label_haptic_volume_up,
            R.id.label_haptic_both_volumes
    };
    private static final int[] HAPTIC_SECONDARY_LABEL_IDS = {
            R.id.label_haptic2_volume_down, R.id.label_haptic2_volume_up,
            R.id.label_haptic2_both_volumes
    };
    private static final int[] HAPTIC_PRIMARY_VALUE_IDS = {
            R.id.value_haptic_volume_down, R.id.value_haptic_volume_up,
            R.id.value_haptic_both_volumes
    };
    private static final int[] HAPTIC_SECONDARY_VALUE_IDS = {
            R.id.value_haptic2_volume_down, R.id.value_haptic2_volume_up,
            R.id.value_haptic2_both_volumes
    };

    private LensSwitch masterSwitch;
    private TextView accessibilityStatus;
    private final TextView[] triggerValues = new TextView[TRIGGER_KEYS.length];
    private final View[] hapticPrimaryRows = new View[TRIGGER_KEYS.length];
    private final View[] hapticSecondaryRows = new View[TRIGGER_KEYS.length];
    private final TextView[] hapticPrimaryLabels = new TextView[TRIGGER_KEYS.length];
    private final TextView[] hapticSecondaryLabels = new TextView[TRIGGER_KEYS.length];
    private final TextView[] hapticPrimaryValues = new TextView[TRIGGER_KEYS.length];
    private final TextView[] hapticSecondaryValues = new TextView[TRIGGER_KEYS.length];
    private final TextView[] externalHapticValues = new TextView[EXT_HAPTIC_SLOTS.length];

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

        masterSwitch.setChecked(HardwareTriggerPrefs.isEnabled(requireContext()));
        View masterRow = view.findViewById(R.id.row_hardware_master);
        if (masterRow != null) masterRow.setOnClickListener(v -> masterSwitch.performClick());
        masterSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                HardwareTriggerPrefs.setEnabled(requireContext(), isChecked));

        LensSwitch lockedSwitch = view.findViewById(R.id.switch_hardware_triggers_locked);
        if (lockedSwitch != null) {
            lockedSwitch.setChecked(HardwareTriggerPrefs.isAllowedWhileLocked(requireContext()));
            View lockedRow = view.findViewById(R.id.row_hardware_locked);
            if (lockedRow != null) lockedRow.setOnClickListener(v -> lockedSwitch.performClick());
            lockedSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                    HardwareTriggerPrefs.setAllowedWhileLocked(requireContext(), isChecked));
        }

        LensSwitch externalSwitch = view.findViewById(R.id.switch_hardware_triggers_external);
        if (externalSwitch != null) {
            externalSwitch.setChecked(HardwareTriggerPrefs.isExternalTriggerApiEnabled(requireContext()));
            View externalRow = view.findViewById(R.id.row_hardware_external);
            if (externalRow != null) externalRow.setOnClickListener(v -> externalSwitch.performClick());
            externalSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                    HardwareTriggerPrefs.setExternalTriggerApiEnabled(requireContext(), isChecked));
        }

        View accessibilityRow = view.findViewById(R.id.row_hardware_accessibility);
        if (accessibilityRow != null) {
            accessibilityRow.setOnClickListener(v ->
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }

        for (int i = 0; i < TRIGGER_KEYS.length; i++) {
            final int index = i;
            triggerValues[i] = view.findViewById(TRIGGER_VALUE_IDS[i]);
            View triggerRow = view.findViewById(TRIGGER_ROW_IDS[i]);
            if (triggerRow != null) {
                triggerRow.setOnClickListener(v ->
                        showActionPicker(ACTION_RESULT_KEYS[index],
                                getString(TRIGGER_TITLE_RES[index])));
            }
            listenAction(ACTION_RESULT_KEYS[i], TRIGGER_KEYS[i]);

            hapticPrimaryRows[i] = view.findViewById(HAPTIC_PRIMARY_ROW_IDS[i]);
            hapticSecondaryRows[i] = view.findViewById(HAPTIC_SECONDARY_ROW_IDS[i]);
            hapticPrimaryLabels[i] = view.findViewById(HAPTIC_PRIMARY_LABEL_IDS[i]);
            hapticSecondaryLabels[i] = view.findViewById(HAPTIC_SECONDARY_LABEL_IDS[i]);
            hapticPrimaryValues[i] = view.findViewById(HAPTIC_PRIMARY_VALUE_IDS[i]);
            hapticSecondaryValues[i] = view.findViewById(HAPTIC_SECONDARY_VALUE_IDS[i]);

            if (hapticPrimaryRows[i] != null) {
                hapticPrimaryRows[i].setOnClickListener(v -> onHapticRowClicked(index, true));
            }
            if (hapticSecondaryRows[i] != null) {
                hapticSecondaryRows[i].setOnClickListener(v -> onHapticRowClicked(index, false));
            }
            listenHapticSlot(HAPTIC_PRIMARY_RESULT_KEYS[i], i, true);
            listenHapticSlot(HAPTIC_SECONDARY_RESULT_KEYS[i], i, false);
        }

        for (int i = 0; i < EXT_HAPTIC_SLOTS.length; i++) {
            final int index = i;
            externalHapticValues[i] = view.findViewById(EXT_HAPTIC_VALUE_IDS[i]);
            TextView label = view.findViewById(EXT_HAPTIC_LABEL_IDS[i]);
            if (label != null) label.setText(hapticRowLabel(EXT_HAPTIC_SLOTS[i]));
            String slotKey = extSlotKey(i);
            String title = extPickerTitle(i);
            View row = view.findViewById(EXT_HAPTIC_ROW_IDS[i]);
            if (row != null) {
                row.setOnClickListener(v -> openHapticStylePicker(
                        EXT_HAPTIC_RESULT_KEYS[index], slotKey, title));
            }
            listenFixedHapticSlot(EXT_HAPTIC_RESULT_KEYS[i], slotKey, title);
        }

        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void listenAction(String resultKey, String prefKey) {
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

    // ---------------------------------------------------------------------
    // End-state haptic rows
    // ---------------------------------------------------------------------

    /**
     * Resolve the configured outcome slot suffix for a row of the given trigger.
     * Rows are dynamic: the same physical rows map to Recording/Idle,
     * Back/Front or Muted/Unmuted depending on the trigger's current action.
     */
    @Nullable
    private String slotSuffixForRow(int triggerIndex, boolean primary) {
        String action = HardwareTriggerPrefs.getAction(requireContext(), TRIGGER_KEYS[triggerIndex]);
        String[] slots = HardwareTriggerPrefs.stateSlotsForAction(action);
        int position = primary ? 0 : 1;
        return position < slots.length ? slots[position] : null;
    }

    @Nullable
    private String slotKeyForRow(int triggerIndex, boolean primary) {
        String suffix = slotSuffixForRow(triggerIndex, primary);
        return suffix == null ? null : HardwareTriggerPrefs.slotKey(TRIGGER_KEYS[triggerIndex], suffix);
    }

    private String pickerTitleForRow(int triggerIndex, boolean primary) {
        String base = getString(TRIGGER_TITLE_RES[triggerIndex]);
        String suffix = slotSuffixForRow(triggerIndex, primary);
        int stateRes = stateLabelRes(suffix);
        return stateRes == 0 ? base : base + " · " + getString(stateRes);
    }

    private void onHapticRowClicked(int triggerIndex, boolean primary) {
        String slotKey = slotKeyForRow(triggerIndex, primary);
        if (slotKey == null) return;
        String resultKey = primary
                ? HAPTIC_PRIMARY_RESULT_KEYS[triggerIndex]
                : HAPTIC_SECONDARY_RESULT_KEYS[triggerIndex];
        openHapticStylePicker(resultKey, slotKey, pickerTitleForRow(triggerIndex, primary));
    }

    private void listenHapticSlot(String resultKey, int triggerIndex, boolean primary) {
        getParentFragmentManager().setFragmentResultListener(resultKey, getViewLifecycleOwner(),
                (key, bundle) -> {
                    String style = bundle.getString(
                            com.fadcam.ui.picker.PickerBottomSheetFragment.BUNDLE_SELECTED_ID);
                    if (style == null) return;
                    String slotKey = slotKeyForRow(triggerIndex, primary);
                    if (slotKey == null) return;
                    HardwareTriggerPrefs.setHaptic(requireContext(), slotKey, style);
                    refresh();
                    if (HardwareTriggerPrefs.HAPTIC_TICK.equals(style)
                            || HardwareTriggerPrefs.HAPTIC_CLICK.equals(style)) {
                        openHapticCountPicker(countKey(resultKey), slotKey,
                                pickerTitleForRow(triggerIndex, primary));
                    } else if (HardwareTriggerPrefs.HAPTIC_VIBRATION.equals(style)) {
                        openHapticDurationPicker(durationKey(resultKey), slotKey,
                                pickerTitleForRow(triggerIndex, primary));
                    }
                });
        getParentFragmentManager().setFragmentResultListener(countKey(resultKey),
                getViewLifecycleOwner(), (key, bundle) -> {
                    if (!bundle.containsKey(
                            com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.RESULT_NUMBER)) {
                        return;
                    }
                    String slotKey = slotKeyForRow(triggerIndex, primary);
                    if (slotKey == null) return;
                    HardwareTriggerPrefs.setHapticCount(requireContext(), slotKey,
                            bundle.getInt(
                                    com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.RESULT_NUMBER));
                    previewHaptic(slotKey);
                    refresh();
                });
        getParentFragmentManager().setFragmentResultListener(durationKey(resultKey),
                getViewLifecycleOwner(), (key, bundle) -> {
                    if (!bundle.containsKey(
                            com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.RESULT_NUMBER)) {
                        return;
                    }
                    String slotKey = slotKeyForRow(triggerIndex, primary);
                    if (slotKey == null) return;
                    HardwareTriggerPrefs.setHapticDurationMs(requireContext(), slotKey,
                            bundle.getInt(
                                    com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.RESULT_NUMBER));
                    previewHaptic(slotKey);
                    refresh();
                });
    }

    private static String extSlotKey(int index) {
        return HardwareTriggerPrefs.slotKey(
                HardwareTriggerPrefs.PROFILE_EXTERNAL, EXT_HAPTIC_SLOTS[index]);
    }

    private String extPickerTitle(int index) {
        String base = getString(R.string.hardware_trigger_external_title);
        int stateRes = stateLabelRes(EXT_HAPTIC_SLOTS[index]);
        return stateRes == 0 ? base : base + " · " + getString(stateRes);
    }

    /** Listeners for a haptic row whose profile slot is fixed (external broadcasts). */
    private void listenFixedHapticSlot(String resultKey, String slotKey, String pickerTitle) {
        getParentFragmentManager().setFragmentResultListener(resultKey, getViewLifecycleOwner(),
                (key, bundle) -> {
                    String style = bundle.getString(
                            com.fadcam.ui.picker.PickerBottomSheetFragment.BUNDLE_SELECTED_ID);
                    if (style == null) return;
                    HardwareTriggerPrefs.setHaptic(requireContext(), slotKey, style);
                    refresh();
                    if (HardwareTriggerPrefs.HAPTIC_TICK.equals(style)
                            || HardwareTriggerPrefs.HAPTIC_CLICK.equals(style)) {
                        openHapticCountPicker(countKey(resultKey), slotKey, pickerTitle);
                    } else if (HardwareTriggerPrefs.HAPTIC_VIBRATION.equals(style)) {
                        openHapticDurationPicker(durationKey(resultKey), slotKey, pickerTitle);
                    }
                });
        getParentFragmentManager().setFragmentResultListener(countKey(resultKey),
                getViewLifecycleOwner(), (key, bundle) -> {
                    if (!bundle.containsKey(
                            com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.RESULT_NUMBER)) {
                        return;
                    }
                    HardwareTriggerPrefs.setHapticCount(requireContext(), slotKey,
                            bundle.getInt(
                                    com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.RESULT_NUMBER));
                    previewHaptic(slotKey);
                    refresh();
                });
        getParentFragmentManager().setFragmentResultListener(durationKey(resultKey),
                getViewLifecycleOwner(), (key, bundle) -> {
                    if (!bundle.containsKey(
                            com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.RESULT_NUMBER)) {
                        return;
                    }
                    HardwareTriggerPrefs.setHapticDurationMs(requireContext(), slotKey,
                            bundle.getInt(
                                    com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.RESULT_NUMBER));
                    previewHaptic(slotKey);
                    refresh();
                });
    }

    private static String countKey(String baseKey) {
        return baseKey + "_count";
    }

    private static String durationKey(String baseKey) {
        return baseKey + "_duration";
    }

    private void previewHaptic(String slotKey) {
        HapticFeedbackPlayer.play(requireContext(),
                HardwareTriggerPrefs.getHaptic(requireContext(), slotKey),
                HardwareTriggerPrefs.getHapticCount(requireContext(), slotKey),
                HardwareTriggerPrefs.getHapticDurationMs(requireContext(), slotKey));
    }

    private void openHapticStylePicker(String resultKey, String slotKey, String triggerTitle) {
        ArrayList<com.fadcam.ui.picker.OptionItem> items = new ArrayList<>();
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.HAPTIC_OFF,
                getString(R.string.hardware_trigger_haptic_off)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.HAPTIC_TICK,
                getString(R.string.hardware_trigger_haptic_tick)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.HAPTIC_CLICK,
                getString(R.string.hardware_trigger_haptic_click)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.HAPTIC_VIBRATION,
                getString(R.string.hardware_trigger_haptic_vibration)));

        String current = HardwareTriggerPrefs.getHaptic(requireContext(), slotKey);
        com.fadcam.ui.picker.PickerBottomSheetFragment sheet =
                com.fadcam.ui.picker.PickerBottomSheetFragment.newInstance(
                        triggerTitle, items, current, resultKey,
                        getString(R.string.hardware_trigger_haptic_picker_helper));
        sheet.show(getParentFragmentManager(), "hw_haptic_picker");
    }

    private void openHapticCountPicker(String resultKey, String slotKey, String triggerTitle) {
        String style = HardwareTriggerPrefs.getHaptic(requireContext(), slotKey);
        String styleLabel = getString(HardwareTriggerPrefs.HAPTIC_TICK.equals(style)
                ? R.string.hardware_trigger_haptic_tick
                : R.string.hardware_trigger_haptic_click);
        com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment sheet =
                com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.newInstance(
                        triggerTitle + " · " + styleLabel,
                        HardwareTriggerPrefs.HAPTIC_MIN_COUNT,
                        HardwareTriggerPrefs.HAPTIC_MAX_COUNT,
                        HardwareTriggerPrefs.getHapticCount(requireContext(), slotKey),
                        getString(R.string.hardware_trigger_haptic_count_hint),
                        0, 0, null, null, resultKey);
        sheet.show(getParentFragmentManager(), resultKey);
    }

    private void openHapticDurationPicker(String resultKey, String slotKey, String triggerTitle) {
        com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment sheet =
                com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.newInstance(
                        triggerTitle + " · "
                                + getString(R.string.hardware_trigger_haptic_vibration),
                        HardwareTriggerPrefs.HAPTIC_MIN_DURATION_MS,
                        HardwareTriggerPrefs.HAPTIC_MAX_DURATION_MS,
                        HardwareTriggerPrefs.getHapticDurationMs(requireContext(), slotKey),
                        getString(R.string.hardware_trigger_haptic_duration_hint),
                        0, 0, null, null, resultKey);
        if (sheet.getArguments() != null) {
            // Live preview button inside the sheet vibrates the selected ms.
            sheet.getArguments().putBoolean(
                    com.fadcam.ui.picker.MaterialNumberPickerBottomSheetFragment.ARG_SHOW_PREVIEW,
                    true);
        }
        sheet.show(getParentFragmentManager(), resultKey);
    }

    private void refreshHapticRows() {
        for (int i = 0; i < TRIGGER_KEYS.length; i++) {
            String action = HardwareTriggerPrefs.getAction(requireContext(), TRIGGER_KEYS[i]);
            String[] slots = HardwareTriggerPrefs.stateSlotsForAction(action);
            boolean showPrimary = slots.length > 0;
            boolean showSecondary = slots.length > 1;

            if (hapticPrimaryRows[i] != null) {
                hapticPrimaryRows[i].setVisibility(showPrimary ? View.VISIBLE : View.GONE);
            }
            if (hapticSecondaryRows[i] != null) {
                hapticSecondaryRows[i].setVisibility(showSecondary ? View.VISIBLE : View.GONE);
            }
            if (showPrimary) {
                if (hapticPrimaryLabels[i] != null) {
                    hapticPrimaryLabels[i].setText(hapticRowLabel(slots[0]));
                }
                String slotKey = HardwareTriggerPrefs.slotKey(TRIGGER_KEYS[i], slots[0]);
                setHapticValue(hapticPrimaryValues[i], slotKey);
            }
            if (showSecondary) {
                if (hapticSecondaryLabels[i] != null) {
                    hapticSecondaryLabels[i].setText(hapticRowLabel(slots[1]));
                }
                String slotKey = HardwareTriggerPrefs.slotKey(TRIGGER_KEYS[i], slots[1]);
                setHapticValue(hapticSecondaryValues[i], slotKey);
            }
        }
        for (int i = 0; i < EXT_HAPTIC_SLOTS.length; i++) {
            setHapticValue(externalHapticValues[i], extSlotKey(i));
        }
    }

    private CharSequence hapticRowLabel(String slotSuffix) {
        int stateRes = stateLabelRes(slotSuffix);
        if (stateRes == 0) {
            return getString(R.string.hardware_trigger_haptic_title);
        }
        return getString(R.string.hardware_trigger_haptic_label_format, getString(stateRes));
    }

    private int stateLabelRes(@Nullable String slotSuffix) {
        if (HardwareTriggerPrefs.SLOT_RECORDING.equals(slotSuffix)) {
            return R.string.hardware_trigger_haptic_state_recording;
        }
        if (HardwareTriggerPrefs.SLOT_IDLE.equals(slotSuffix)) {
            return R.string.hardware_trigger_haptic_state_idle;
        }
        if (HardwareTriggerPrefs.SLOT_CAMERA_BACK.equals(slotSuffix)) {
            return R.string.hardware_trigger_haptic_state_camera_back;
        }
        if (HardwareTriggerPrefs.SLOT_CAMERA_FRONT.equals(slotSuffix)) {
            return R.string.hardware_trigger_haptic_state_camera_front;
        }
        if (HardwareTriggerPrefs.SLOT_MUTED.equals(slotSuffix)) {
            return R.string.hardware_trigger_haptic_state_muted;
        }
        if (HardwareTriggerPrefs.SLOT_UNMUTED.equals(slotSuffix)) {
            return R.string.hardware_trigger_haptic_state_unmuted;
        }
        return 0;
    }

    private void setHapticValue(TextView view, String slotKey) {
        if (view == null) return;
        String style = HardwareTriggerPrefs.getHaptic(requireContext(), slotKey);
        view.setText(hapticSummary(slotKey));
        view.setTextColor(HardwareTriggerPrefs.HAPTIC_OFF.equals(style)
                ? 0xFF8B949E : 0xFF4CAF50);
    }

    private String hapticSummary(String slotKey) {
        String style = HardwareTriggerPrefs.getHaptic(requireContext(), slotKey);
        if (HardwareTriggerPrefs.HAPTIC_TICK.equals(style)) {
            return getString(R.string.hardware_trigger_haptic_summary_tick,
                    HardwareTriggerPrefs.getHapticCount(requireContext(), slotKey));
        }
        if (HardwareTriggerPrefs.HAPTIC_CLICK.equals(style)) {
            return getString(R.string.hardware_trigger_haptic_summary_click,
                    HardwareTriggerPrefs.getHapticCount(requireContext(), slotKey));
        }
        if (HardwareTriggerPrefs.HAPTIC_VIBRATION.equals(style)) {
            return getString(R.string.hardware_trigger_haptic_summary_vibration,
                    HardwareTriggerPrefs.getHapticDurationMs(requireContext(), slotKey));
        }
        return getString(R.string.hardware_trigger_haptic_off);
    }

    // ---------------------------------------------------------------------
    // Action picker
    // ---------------------------------------------------------------------

    private void showActionPicker(String resultKey, String triggerTitle) {
        ArrayList<com.fadcam.ui.picker.OptionItem> items = new ArrayList<>();
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_NONE,
                getString(R.string.hardware_trigger_action_none)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_START_CAMERA_RECORDING,
                getString(R.string.hardware_trigger_action_start_camera_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_STOP_CAMERA_RECORDING,
                getString(R.string.hardware_trigger_action_stop_camera_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_TOGGLE_CAMERA_RECORDING,
                getString(R.string.hardware_trigger_action_toggle_camera_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_START_SCREEN_RECORDING,
                getString(R.string.hardware_trigger_action_start_screen_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_STOP_SCREEN_RECORDING,
                getString(R.string.hardware_trigger_action_stop_screen_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_TOGGLE_SCREEN_RECORDING,
                getString(R.string.hardware_trigger_action_toggle_screen_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_START_MIC_RECORDING,
                getString(R.string.hardware_trigger_action_start_mic_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_STOP_MIC_RECORDING,
                getString(R.string.hardware_trigger_action_stop_mic_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_TOGGLE_MIC_RECORDING,
                getString(R.string.hardware_trigger_action_toggle_mic_recording)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_TAKE_PHOTO,
                getString(R.string.hardware_trigger_action_take_photo)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_SWITCH_CAMERA,
                getString(R.string.hardware_trigger_action_switch_camera)));
        items.add(new com.fadcam.ui.picker.OptionItem(
                HardwareTriggerPrefs.ACTION_SCREENSHOT,
                getString(R.string.hardware_trigger_action_screenshot)));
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
        for (int i = 0; i < ACTION_RESULT_KEYS.length; i++) {
            if (ACTION_RESULT_KEYS[i].equals(resultKey)) {
                return HardwareTriggerPrefs.getAction(requireContext(), TRIGGER_KEYS[i]);
            }
        }
        return HardwareTriggerPrefs.ACTION_NONE;
    }

    // ---------------------------------------------------------------------
    // Header / value rendering
    // ---------------------------------------------------------------------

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
        for (int i = 0; i < TRIGGER_KEYS.length; i++) {
            setValue(triggerValues[i],
                    HardwareTriggerPrefs.getAction(requireContext(), TRIGGER_KEYS[i]));
        }
        refreshHapticRows();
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
            case HardwareTriggerPrefs.ACTION_START_CAMERA_RECORDING:
                return getString(R.string.hardware_trigger_action_start_camera_recording);
            case HardwareTriggerPrefs.ACTION_STOP_CAMERA_RECORDING:
                return getString(R.string.hardware_trigger_action_stop_camera_recording);
            case HardwareTriggerPrefs.ACTION_TOGGLE_CAMERA_RECORDING:
                return getString(R.string.hardware_trigger_action_toggle_camera_recording);
            case HardwareTriggerPrefs.ACTION_START_SCREEN_RECORDING:
                return getString(R.string.hardware_trigger_action_start_screen_recording);
            case HardwareTriggerPrefs.ACTION_STOP_SCREEN_RECORDING:
                return getString(R.string.hardware_trigger_action_stop_screen_recording);
            case HardwareTriggerPrefs.ACTION_TOGGLE_SCREEN_RECORDING:
                return getString(R.string.hardware_trigger_action_toggle_screen_recording);
            case HardwareTriggerPrefs.ACTION_START_MIC_RECORDING:
                return getString(R.string.hardware_trigger_action_start_mic_recording);
            case HardwareTriggerPrefs.ACTION_STOP_MIC_RECORDING:
                return getString(R.string.hardware_trigger_action_stop_mic_recording);
            case HardwareTriggerPrefs.ACTION_TOGGLE_MIC_RECORDING:
                return getString(R.string.hardware_trigger_action_toggle_mic_recording);
            case HardwareTriggerPrefs.ACTION_TAKE_PHOTO:
                return getString(R.string.hardware_trigger_action_take_photo);
            case HardwareTriggerPrefs.ACTION_SWITCH_CAMERA:
                return getString(R.string.hardware_trigger_action_switch_camera);
            case HardwareTriggerPrefs.ACTION_SCREENSHOT:
                return getString(R.string.hardware_trigger_action_screenshot);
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
