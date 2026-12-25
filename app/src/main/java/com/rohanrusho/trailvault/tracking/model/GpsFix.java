package com.rohanrusho.trailvault.tracking.model;

/**
 * Provider-agnostic GPS fix sample.
 */
public class GpsFix {
    public final double latitude;
    public final double longitude;
    public final boolean hasAltitude;
    public final double altitudeM;
    public final float horizontalAccuracyM;
    public final boolean hasVerticalAccuracy;
    public final float verticalAccuracyM;
    public final boolean hasSpeed;
    public final float speedMs;
    public final boolean hasBearing;
    public final float bearingDeg;
    public final long timestampMs;
    public final String provider;

    public GpsFix(double latitude, double longitude, boolean hasAltitude, double altitudeM,
                  float horizontalAccuracyM, boolean hasVerticalAccuracy, float verticalAccuracyM,
                  boolean hasSpeed, float speedMs, boolean hasBearing, float bearingDeg,
                  long timestampMs, String provider) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.hasAltitude = hasAltitude;
        this.altitudeM = altitudeM;
        this.horizontalAccuracyM = horizontalAccuracyM;
        this.hasVerticalAccuracy = hasVerticalAccuracy;
        this.verticalAccuracyM = verticalAccuracyM;
        this.hasSpeed = hasSpeed;
        this.speedMs = speedMs;
        this.hasBearing = hasBearing;
        this.bearingDeg = bearingDeg;
        this.timestampMs = timestampMs;
        this.provider = provider == null ? "gps" : provider;
    }
}
