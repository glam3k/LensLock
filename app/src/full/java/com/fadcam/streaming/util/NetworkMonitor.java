package com.fadcam.streaming.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import com.fadcam.FLog;
import com.fadcam.streaming.model.NetworkHealth;

/**
 * Monitors the local network link for the LAN dashboard.
 *
 * This class intentionally performs no internet requests and no speed tests.
 * It only samples the Wi-Fi/cellular signal level and exposes that to the UI.
 * The dashboard is LAN-only, so internet reachability and bandwidth to third
 * parties are irrelevant and would leak traffic.
 */
public class NetworkMonitor {
    private static final String TAG = "NetworkMonitor";
    private static final long REFRESH_INTERVAL_MS = 120000;

    private static NetworkMonitor instance;

    private final NetworkHealth networkHealth;
    private final Handler mainHandler;
    private Context appContext;
    private boolean isMonitoring;

    private NetworkMonitor() {
        this.networkHealth = new NetworkHealth();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.isMonitoring = false;
    }

    public static synchronized NetworkMonitor getInstance() {
        if (instance == null) {
            instance = new NetworkMonitor();
        }
        return instance;
    }

    /**
     * Initialize with application context.
     */
    public void initialize(Context context) {
        this.appContext = context.getApplicationContext();
    }

    /**
     * Start periodic signal sampling.
     */
    public void startMonitoring() {
        if (isMonitoring) return;
        isMonitoring = true;
        scheduleNextRefresh(0);
    }

    /**
     * Stop signal sampling.
     */
    public void stopMonitoring() {
        isMonitoring = false;
        mainHandler.removeCallbacksAndMessages(null);
    }

    private void scheduleNextRefresh(long delayMs) {
        if (!isMonitoring) return;

        mainHandler.postDelayed(() -> {
            refreshSignal();
            scheduleNextRefresh(REFRESH_INTERVAL_MS);
        }, delayMs);
    }

    /**
     * Refresh the cached signal level. No network traffic is generated.
     */
    private void refreshSignal() {
        int signalLevel = getSignalLevel();
        networkHealth.updateSignal(signalLevel);
        FLog.d(TAG, "Signal level: " + signalLevel + "/4 - Status: " + networkHealth.getStatusString());
    }

    /**
     * Get Wi-Fi or cellular signal level (0-4).
     * Returns -1 if unknown, disconnected, or permission missing.
     */
    @SuppressWarnings("deprecation") // WifiManager.getConnectionInfo/calculateSignalLevel; no modern equivalent for RSSI bars
    public int getSignalLevel() {
        if (appContext == null) {
            FLog.w(TAG, "getSignalLevel: appContext is null");
            return -1;
        }

        try {
            ConnectivityManager cm = (ConnectivityManager)
                appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return -1;

            Network activeNetwork = cm.getActiveNetwork();
            if (activeNetwork == null) return -1;

            NetworkCapabilities caps = cm.getNetworkCapabilities(activeNetwork);
            if (caps == null) return -1;

            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                WifiManager wm = (WifiManager) appContext.getSystemService(Context.WIFI_SERVICE);
                if (wm != null) {
                    WifiInfo info = wm.getConnectionInfo();
                    if (info != null && info.getRssi() != -127) {
                        return WifiManager.calculateSignalLevel(info.getRssi(), 5); // 0-4
                    }
                }
            } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    android.telephony.TelephonyManager tm = (android.telephony.TelephonyManager)
                        appContext.getSystemService(Context.TELEPHONY_SERVICE);
                    if (tm != null) {
                        android.telephony.SignalStrength ss = tm.getSignalStrength();
                        if (ss != null) {
                            return ss.getLevel(); // 0-4
                        }
                    }
                }
                return 2;
            } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                return 4;
            }
        } catch (Exception e) {
            FLog.w(TAG, "Failed to get signal level: " + e.getMessage());
        }

        return -1;
    }

    /**
     * Get current network health.
     */
    public NetworkHealth getNetworkHealth() {
        return networkHealth;
    }

    /**
     * Refresh immediately. This only re-reads the local signal level.
     */
    public void testNow() {
        if (appContext != null) {
            refreshSignal();
        }
    }

    /**
     * Cleanup resources.
     */
    public void shutdown() {
        stopMonitoring();
    }
}
