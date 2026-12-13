package com.fadcam.ui;

import com.fadcam.Log;
import com.fadcam.FLog;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.fadcam.ui.LensSwitch;
import androidx.fragment.app.DialogFragment;
import com.fadcam.R;
import com.fadcam.MainActivity;
import com.fadcam.SharedPreferencesManager;
import com.fadcam.ui.picker.OptionItem;
import com.fadcam.ui.picker.PickerBottomSheetFragment;
import com.fadcam.ui.OverlayNavUtil;
import com.google.android.material.sidesheet.SideSheetDialog;

/**
 * HomeSidebarFragment
 * Side overlay with settings-style grouped rows for Home options (tips, etc).
 * Based on RecordsSidebarFragment pattern.
 */
public class HomeSidebarFragment extends DialogFragment {

    /** Tap state of the app-age row: false = age, true = exact install moment. */

    private String resultKey = "home_sidebar_result";

    /** Currently open sidebar instance, so the reorder sheet can refresh it directly. */
    private static HomeSidebarFragment sActiveInstance;

    public static HomeSidebarFragment newInstance() {
        return new HomeSidebarFragment();
    }

    public void setResultKey(String key) {
        this.resultKey = key;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        // Create a Material SideSheetDialog to host the sidebar content
        SideSheetDialog dialog = new SideSheetDialog(requireContext());

        // Make window background fully transparent so our gradient shape shows without gray corners
        if (dialog.getWindow() != null) {
            android.view.Window window = dialog.getWindow();
            window.setBackgroundDrawable(
                new android.graphics.drawable.ColorDrawable(
                    android.graphics.Color.TRANSPARENT
                )
            );
            // Remove decor view padding/insets that can cause gray strips
            android.view.View decor = window.getDecorView();
            if (decor instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) decor).setPadding(0, 0, 0, 0);
                decor.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            }
        }
        
        // Use setOnShowListener to clear any Material Components backgrounds after dialog is shown
        dialog.setOnShowListener(d -> {
            android.view.View container = dialog.findViewById(android.R.id.content);
            if (container != null && container instanceof android.view.ViewGroup) {
                android.view.ViewGroup group = (android.view.ViewGroup) container;
                // Recursively clear backgrounds from all child views that Material added
                clearMaterialBackgrounds(group);
            }
        });
        
        return dialog;
    }
    
    /** Toggles the age row between "using it for …" and the exact install moment. */
    private void clearMaterialBackgrounds(android.view.ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            android.view.View child = group.getChildAt(i);
            // Skip the actual content (ScrollView with our gradient drawable)
            if (child.getId() != R.id.home_sidebar_root_scroll) {
                child.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                if (child instanceof android.view.ViewGroup) {
                    clearMaterialBackgrounds((android.view.ViewGroup) child);
                }
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(
        @NonNull LayoutInflater inflater,
        @Nullable ViewGroup container,
        @Nullable Bundle savedInstanceState
    ) {
        // Inflate the side sheet content (modal side sheet provided by Material components)
        return inflater.inflate(
            R.layout.fragment_home_sidebar,
            container,
            false
        );
    }

    @Override
    public void onViewCreated(
        @NonNull View view,
        @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);
        sActiveInstance = this;

        // Handle close button
        ImageView closeButton = view.findViewById(R.id.home_sidebar_close_btn);
        if (closeButton != null) {
            // Tiny 14dp icon: bigger press scale so the animation is visible.
            com.fadcam.Utils.attachPressScale(closeButton, 1.2f);
            closeButton.setOnClickListener(v -> dismiss());
        }

        // Tips row
        View tipsRow = view.findViewById(R.id.row_tips);
        if (tipsRow != null) {
            tipsRow.setOnClickListener(v -> {
                openTipsPicker();
                dismiss();
            });
        }

        // Preview control row - bind to existing layout elements and use centralized strings/prefs.
        try {
            final SharedPreferencesManager sp =
                SharedPreferencesManager.getInstance(requireContext());

            View previewRow = view.findViewById(R.id.row_preview_toggle);
            if (previewRow != null) {
                TextView tvTitle = previewRow.findViewById(R.id.tv_preview_toggle_title);
                TextView tvSub   = previewRow.findViewById(R.id.tv_preview_toggle_sub);
                LensSwitch swPreview = previewRow.findViewById(R.id.iv_preview_toggle);

                if (tvTitle != null) tvTitle.setText(R.string.ui_preview_area);

                boolean current = Boolean.TRUE.equals(sp.isPreviewEnabled());
                if (tvSub != null) {
                    tvSub.setText(current
                        ? getString(R.string.setting_enabled_msg)
                        : getString(R.string.setting_disabled_msg));
                }
                if (swPreview != null) {
                    swPreview.setChecked(current);
                    swPreview.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        sp.setPreviewEnabled(isChecked);
                        if (tvSub != null) {
                            tvSub.setText(isChecked
                                ? getString(R.string.setting_enabled_msg)
                                : getString(R.string.setting_disabled_msg));
                        }
                        try {
                            Bundle b = new Bundle();
                            b.putBoolean("preview_enabled", isChecked);
                            getParentFragmentManager().setFragmentResult(resultKey, b);
                        } catch (Exception ignored) {}
                    });
                    previewRow.setOnClickListener(v -> swPreview.performClick());
                }
            }

            View quickActionsRow = view.findViewById(R.id.row_preview_quick_actions_toggle);
            if (quickActionsRow != null) {
                TextView tvSub = quickActionsRow.findViewById(R.id.tv_preview_quick_actions_sub);
                LensSwitch sw = quickActionsRow.findViewById(R.id.switch_preview_quick_actions_toggle);
                if (sw != null) {
                    boolean current = sp.isPreviewQuickActionsAlwaysVisible();
                    sw.setChecked(current);
                    if (tvSub != null) {
                        tvSub.setText(current
                            ? getString(R.string.preview_quick_actions_state_always)
                            : getString(R.string.preview_quick_actions_state_recording_only));
                    }
                    sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        sp.setPreviewQuickActionsAlwaysVisible(isChecked);
                        if (tvSub != null) {
                            tvSub.setText(isChecked
                                ? getString(R.string.preview_quick_actions_state_always)
                                : getString(R.string.preview_quick_actions_state_recording_only));
                        }
                        try {
                            Bundle b = new Bundle();
                            b.putBoolean("preview_quick_actions_always_visible", isChecked);
                            getParentFragmentManager().setFragmentResult(resultKey, b);
                        } catch (Exception ignored) {}
                    });
                    quickActionsRow.setOnClickListener(v -> sw.performClick());
                }
            }

            View gridRow = view.findViewById(R.id.row_grid_lines);
            if (gridRow != null) {
                TextView tvGridSub = gridRow.findViewById(R.id.tv_grid_lines_sub);
                LensSwitch swGrid = gridRow.findViewById(R.id.switch_grid_lines);
                if (swGrid != null) {
                    boolean gridEnabled = sp.isGridLinesEnabled();
                    swGrid.setChecked(gridEnabled);
                    if (tvGridSub != null) {
                        tvGridSub.setText(gridEnabled
                            ? getString(R.string.setting_enabled_msg)
                            : getString(R.string.setting_disabled_msg));
                    }
                    swGrid.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        sp.setGridLinesEnabled(isChecked);
                        if (tvGridSub != null) {
                            tvGridSub.setText(isChecked
                                ? getString(R.string.setting_enabled_msg)
                                : getString(R.string.setting_disabled_msg));
                        }
                        try {
                            Bundle b = new Bundle();
                            b.putBoolean("grid_lines_enabled", isChecked);
                            getParentFragmentManager().setFragmentResult(resultKey, b);
                        } catch (Exception ignored) {}
                    });
                    gridRow.setOnClickListener(v -> swGrid.performClick());
                }
            }
        } catch (Exception e) {
            FLog.w(
                "HomeSidebar",
                "Failed to bind preview control",
                e
            );
        }


        // App info footer: package + version name + version code (long-press to copy)
        android.widget.TextView tvAppInfo = view.findViewById(R.id.tv_app_info);
        android.view.View rowAppInfo = view.findViewById(R.id.row_app_info);
        if (tvAppInfo != null && rowAppInfo != null) {
            String pkg = "";
            String ver = "";
            long code = 0L;
            try {
                android.content.pm.PackageManager pm = requireContext().getPackageManager();
                String packageName = requireContext().getPackageName();
                android.content.pm.PackageInfo pi = pm.getPackageInfo(packageName, 0);
                pkg = packageName;
                ver = pi.versionName != null ? pi.versionName : "";
                code = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P
                        ? pi.getLongVersionCode() : pi.versionCode;
            } catch (Exception e) {
                FLog.w("HomeSidebar", "Failed to read app info", e);
            }
            final String infoText = "v" + ver + " (" + code + ")";
            tvAppInfo.setText(infoText);
            rowAppInfo.setOnLongClickListener(v -> {
                try {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) requireContext()
                                    .getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(android.content.ClipData.newPlainText(com.fadcam.BuildConfig.BRAND_NAME + " app info", infoText));
                    }
                    android.widget.Toast.makeText(requireContext(), getString(R.string.copied_to_clipboard), android.widget.Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    FLog.w("HomeSidebar", "Copy failed", e);
                }
                return true;
            });
        }

        // Copyright: prefix + year on separate lines
        android.widget.TextView tvCopyLine1 = view.findViewById(R.id.tv_copyright_line1);
        android.widget.TextView tvCopyYear = view.findViewById(R.id.tv_copyright_year);
        if (tvCopyLine1 != null && tvCopyYear != null) {
            String copyright = getString(R.string.home_sidebar_copyright, com.fadcam.BuildConfig.BRAND_NAME);
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("([^0-9]*)(20\\d{2}\\s*–\\s*20\\d{2}|20\\d{4}).*")
                    .matcher(copyright);
            if (m.matches()) {
                tvCopyLine1.setText(m.group(1).trim());
                tvCopyYear.setText(m.group(2).trim());
            } else {
                tvCopyLine1.setText(copyright);
                tvCopyYear.setText("");
            }
        }

        // Mini Apps Section
        setupMiniAppRows(view);

    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (sActiveInstance == this) sActiveInstance = null;
        // LensSwitch handles its own animation cleanup via onDetachedFromWindow().
    }

    private void setupMiniAppRows(View view) {
        // Mini apps are Full-only in Lite — hide the whole section (title + container)
        if (com.fadcam.BuildConfig.LITE_EDITION) {
            int[] miniAppViews = {R.id.mini_apps_group_title, R.id.mini_apps_list_container};
            for (int id : miniAppViews) {
                View v = view.findViewById(id);
                if (v != null) v.setVisibility(android.view.View.GONE);
            }
            return;
        }
        View torchRow = view.findViewById(R.id.row_mini_app_torch);
        if (torchRow != null) {
            torchRow.setOnClickListener(v -> {
                try {
                    if (com.fadcam.FeatureRegistry.features().openTorchTool(requireActivity())) {
                        dismiss();
                    }
                } catch (Exception e) {
                    FLog.w("HomeSidebar", "Failed to open torch tool", e);
                }
            });
        }
        View qrScannerRow = view.findViewById(R.id.row_mini_app_qr_scanner);
        if (qrScannerRow != null) {
            qrScannerRow.setOnClickListener(v -> {
                if (com.fadcam.FeatureRegistry.features().openQrScanner(getContext())) {
                    dismiss();
                }
            });
        }
    }

    private void openTipsPicker() {
        // Use the new TipsCarouselFragment for better tips display
        TipsCarouselFragment tipsCarousel = TipsCarouselFragment.newInstance();
        tipsCarousel.show(getParentFragmentManager(), "tips_carousel");
    }

    @Override
    public int getTheme() {
        return R.style.CustomSideSheetDialogTheme;
    }

    private void setupCard(View v, int cardId, int verId, String cur, String latest, Runnable onClick) {
        View c = v.findViewById(cardId);
        android.widget.TextView t = v.findViewById(verId);
        if (c == null || t == null) return;
        String text = "v" + cur + "  >>  v" + latest;
        android.text.SpannableString sp = new android.text.SpannableString(text);
        int curEnd = ("v" + cur).length();
        
        // Determine colors based on card type
        int currentColor = 0xFFFF5252; // Default red for current version
        int newColor = 0xFF66BB6A;     // Default green for new version

        sp.setSpan(new android.text.style.ForegroundColorSpan(currentColor), 0, curEnd, 0);
        sp.setSpan(new android.text.style.ForegroundColorSpan(newColor), curEnd, text.length(), 0);
        t.setText(sp);
        c.setVisibility(View.VISIBLE);
        c.setOnClickListener(ignored -> onClick.run());
        if (c instanceof android.view.ViewGroup && ((android.view.ViewGroup)c).getChildCount() > 0) {
            com.fadcam.utils.ShimmerEffectHelper.applyShimmerEffect(((android.view.ViewGroup)c).getChildAt(0));
        }
    }

    private void hideCard(View v, int cardId) { View c = v.findViewById(cardId); if (c != null) c.setVisibility(View.GONE); }

    private String getAppVersion() {
        try { return requireActivity().getPackageManager().getPackageInfo(requireActivity().getPackageName(), 0).versionName; }
        catch (Exception e) { return ""; }
    }
}
