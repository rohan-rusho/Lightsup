package com.rohanrusho.trailvault.data.model;

/**
 * Tracking accuracy/battery profiles.
 */
public enum TrackingMode {
    HIGH_ACCURACY("High Accuracy", 2000L, 3f, 25f),
    BALANCED("Balanced", 4000L, 5f, 35f),
    BATTERY_SAVER("Battery Saver", 10000L, 12f, 50f);

    private final String displayName;
    private final long defaultIntervalMs;
    private final float defaultMinDistanceM;
    private final float defaultAccuracyThresholdM;

    TrackingMode(String displayName, long defaultIntervalMs, float defaultMinDistanceM, float defaultAccuracyThresholdM) {
        this.displayName = displayName;
        this.defaultIntervalMs = defaultIntervalMs;
        this.defaultMinDistanceM = defaultMinDistanceM;
        this.defaultAccuracyThresholdM = defaultAccuracyThresholdM;
    }

    public String getDisplayName() { return displayName; }
    public long getDefaultIntervalMs() { return defaultIntervalMs; }
    public float getDefaultMinDistanceM() { return defaultMinDistanceM; }
    public float getDefaultAccuracyThresholdM() { return defaultAccuracyThresholdM; }
}
