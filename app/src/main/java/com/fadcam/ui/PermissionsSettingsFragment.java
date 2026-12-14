package com.fadcam.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.fadcam.R;
import com.fadcam.service.FadRecScreenshotAccessibilityService;

/**
 * One place for runtime permissions and Android special-access screens.
 * MediaProjection consent cannot be pre-granted; it is requested by Android
 * when screen recording starts.
 */
public class PermissionsSettingsFragment extends BaseFragment {

    private static final int STATUS_GRANTED = 0xFF4CAF50;
    private static final int STATUS_NEEDED = 0xFFFFA726;
    private static final int STATUS_OPTIONAL = 0xFF8B949E;

    private TextView statusCameraMic;
    private TextView statusMedia;
    private TextView statusNotifications;
    private TextView statusLocation;
    private TextView statusScreenshot;
    private TextView statusOverlay;
    private TextView statusAllFiles;
    private TextView statusBattery;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> refreshStatuses());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings_permissions, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View back = view.findViewById(R.id.back_button);
        if (back != null) back.setOnClickListener(v -> OverlayNavUtil.dismiss(requireActivity()));

        statusCameraMic = view.findViewById(R.id.status_camera_mic);
        statusMedia = view.findViewById(R.id.status_media);
        statusNotifications = view.findViewById(R.id.status_notifications);
        statusLocation = view.findViewById(R.id.status_location);
        statusScreenshot = view.findViewById(R.id.status_screenshot);
        statusOverlay = view.findViewById(R.id.status_overlay);
        statusAllFiles = view.findViewById(R.id.status_all_files);
        statusBattery = view.findViewById(R.id.status_battery);

        bind(view, R.id.row_perm_camera_mic, () -> request(
                new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}));
        bind(view, R.id.row_perm_media, () -> request(mediaPermissions()));
        bind(view, R.id.row_perm_notifications, this::requestNotifications);
        bind(view, R.id.row_perm_location, () -> request(
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION}));
        bind(view, R.id.row_perm_screenshot, () -> openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        bind(view, R.id.row_perm_overlay, this::openOverlaySettings);
        bind(view, R.id.row_perm_all_files, this::openAllFilesSettings);
        bind(view, R.id.row_perm_battery, this::openBatterySettings);
        bind(view, R.id.row_perm_app_settings, this::openAppSettings);

        refreshStatuses();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshStatuses();
    }

    private void bind(View root, int id, Runnable action) {
        View row = root.findViewById(id);
        if (row != null) row.setOnClickListener(v -> action.run());
    }

    private void request(String[] permissions) {
        if (permissions.length > 0) permissionLauncher.launch(permissions);
    }

    private String[] mediaPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return new String[]{Manifest.permission.READ_MEDIA_VIDEO};
        }
        return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE};
    }

    private void requestNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            request(new String[]{Manifest.permission.POST_NOTIFICATIONS});
        }
    }

    private void refreshStatuses() {
        boolean camera = granted(Manifest.permission.CAMERA);
        boolean mic = granted(Manifest.permission.RECORD_AUDIO);
        setStatus(statusCameraMic, camera && mic, false);

        setStatus(statusMedia, mediaGranted(), false);
        setStatus(statusNotifications, notificationGranted(), false);

        boolean location = granted(Manifest.permission.ACCESS_FINE_LOCATION)
                || granted(Manifest.permission.ACCESS_COARSE_LOCATION);
        setStatus(statusLocation, location, true);

        setStatus(statusScreenshot,
                FadRecScreenshotAccessibilityService.isServiceEnabled(requireContext()), false);

        setStatus(statusOverlay, Settings.canDrawOverlays(requireContext()), false);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            setStatus(statusAllFiles, Environment.isExternalStorageManager(), false);
        } else {
            setStatus(statusAllFiles, mediaGranted(), false);
        }

        PowerManager pm = (PowerManager) requireContext().getSystemService(android.content.Context.POWER_SERVICE);
        setStatus(statusBattery,
                pm != null && pm.isIgnoringBatteryOptimizations(requireContext().getPackageName()),
                false);
    }

    private boolean granted(String permission) {
        return ContextCompat.checkSelfPermission(requireContext(), permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean mediaGranted() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return granted(Manifest.permission.READ_MEDIA_VIDEO);
        }
        return granted(Manifest.permission.READ_EXTERNAL_STORAGE)
                && granted(Manifest.permission.WRITE_EXTERNAL_STORAGE);
    }

    private boolean notificationGranted() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || granted(Manifest.permission.POST_NOTIFICATIONS);
    }

    private void setStatus(TextView view, boolean granted, boolean optional) {
        if (view == null) return;
        view.setText(granted
                ? R.string.permission_status_granted
                : (optional ? R.string.permission_status_optional : R.string.permission_status_needed));
        view.setTextColor(granted ? STATUS_GRANTED : (optional ? STATUS_OPTIONAL : STATUS_NEEDED));
    }

    private void openOverlaySettings() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + requireContext().getPackageName()));
        startSafely(intent);
    }

    private void openAllFilesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + requireContext().getPackageName()));
            if (startSafely(intent)) return;
        }
        openAppSettings();
    }

    private void openBatterySettings() {
        Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:" + requireContext().getPackageName()));
        if (!startSafely(intent)) openAppSettings();
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + requireContext().getPackageName()));
        startSafely(intent);
    }

    private void openSettings(String action) {
        startSafely(new Intent(action));
    }

    private boolean startSafely(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
