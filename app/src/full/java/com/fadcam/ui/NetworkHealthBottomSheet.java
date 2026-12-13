package com.fadcam.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.fadcam.R;
import com.fadcam.streaming.model.NetworkHealth;
import com.fadcam.streaming.util.NetworkMonitor;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * Bottom sheet showing LAN link health derived from Wi-Fi signal strength.
 */
public class NetworkHealthBottomSheet extends BottomSheetDialogFragment {

    private TextView statusText;
    private TextView signalStrengthText;
    private View bar1, bar2, bar3, bar4;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_network_health, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        statusText = view.findViewById(R.id.network_status_text);
        signalStrengthText = view.findViewById(R.id.signal_strength_text);
        bar1 = view.findViewById(R.id.bar1);
        bar2 = view.findViewById(R.id.bar2);
        bar3 = view.findViewById(R.id.bar3);
        bar4 = view.findViewById(R.id.bar4);

        loadNetworkData();
    }

    private void loadNetworkData() {
        NetworkHealth health = NetworkMonitor.getInstance().getNetworkHealth();

        statusText.setText(capitalize(health.getStatusString()));
        statusText.setTextColor(health.getStatusColorInt());

        int signalLevel = health.getSignalLevel();
        if (signalLevel >= 0) {
            signalStrengthText.setText(signalLevel + "/4");
            updateSignalBars(signalLevel);
        } else {
            signalStrengthText.setText(getString(R.string.network_unknown));
            updateSignalBars(-1);
        }
    }

    private void updateSignalBars(int level) {
        int activeColor = 0xFF4CAF50;
        if (level < 2) activeColor = 0xFFFF5252;
        else if (level < 3) activeColor = 0xFFFFA726;

        int inactiveColor = 0xFF444444;

        bar1.setBackgroundColor(level >= 1 ? activeColor : inactiveColor);
        bar2.setBackgroundColor(level >= 2 ? activeColor : inactiveColor);
        bar3.setBackgroundColor(level >= 3 ? activeColor : inactiveColor);
        bar4.setBackgroundColor(level >= 4 ? activeColor : inactiveColor);
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}
