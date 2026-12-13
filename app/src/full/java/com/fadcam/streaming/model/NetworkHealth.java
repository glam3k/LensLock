package com.fadcam.streaming.model;

/**
 * Model class for LAN link health derived from Wi-Fi signal strength only.
 * No internet speed tests or third-party requests are performed.
 */
public class NetworkHealth {
    public enum Status {
        EXCELLENT,
        GOOD,
        MODERATE,
        POOR,
        UNKNOWN
    }

    private Status status;
    private long lastMeasurementTime;
    private int signalLevel; // 0-4 bars, -1 for unknown

    public NetworkHealth() {
        this.status = Status.UNKNOWN;
        this.lastMeasurementTime = 0;
        this.signalLevel = -1;
    }

    /**
     * Update the cached signal level and derive a status from it.
     */
    public void updateSignal(int signalLevel) {
        this.signalLevel = signalLevel;
        this.lastMeasurementTime = System.currentTimeMillis();

        if (signalLevel >= 4) {
            status = Status.EXCELLENT;
        } else if (signalLevel == 3) {
            status = Status.GOOD;
        } else if (signalLevel == 2) {
            status = Status.MODERATE;
        } else if (signalLevel >= 0) {
            status = Status.POOR;
        } else {
            status = Status.UNKNOWN;
        }
    }

    /**
     * Check if the last update is stale (older than 5 minutes).
     */
    public boolean isMeasurementStale() {
        if (lastMeasurementTime == 0) return true;
        return (System.currentTimeMillis() - lastMeasurementTime) > 300000;
    }

    /**
     * Get status as lowercase string.
     */
    public String getStatusString() {
        return status.toString().toLowerCase();
    }

    /**
     * Get color code for status (hex string).
     */
    public String getStatusColorHex() {
        switch (status) {
            case EXCELLENT: return "#4CAF50";
            case GOOD: return "#2196F3";
            case MODERATE: return "#FFA726";
            case POOR: return "#FF5252";
            default: return "#9E9E9E";
        }
    }

    /**
     * Get status color as Android color int.
     */
    public int getStatusColorInt() {
        switch (status) {
            case EXCELLENT: return 0xFF4CAF50;
            case GOOD: return 0xFF2196F3;
            case MODERATE: return 0xFFFFA726;
            case POOR: return 0xFFFF5252;
            default: return 0xFF9E9E9E;
        }
    }

    public Status getStatus() {
        return status;
    }

    public int getSignalLevel() {
        return signalLevel;
    }

    public long getLastMeasurementTime() {
        return lastMeasurementTime;
    }

    /**
     * Convert to JSON string (signal level only).
     */
    public String toJson() {
        return String.format(java.util.Locale.US,
            "{\"status\": \"%s\", \"signalLevel\": %d, \"lastMeasurementMs\": %d, \"isStale\": %s}",
            getStatusString(),
            signalLevel,
            lastMeasurementTime,
            isMeasurementStale()
        );
    }
}
