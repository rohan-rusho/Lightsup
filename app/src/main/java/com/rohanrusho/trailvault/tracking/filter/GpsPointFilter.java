package com.rohanrusho.trailvault.tracking.filter;

import com.rohanrusho.trailvault.tracking.math.GeoCalculator;
import com.rohanrusho.trailvault.tracking.model.GpsFix;
import com.rohanrusho.trailvault.tracking.model.GpsSignalStatus;

/**
 * Validates raw GPS fixes against accuracy, coordinate validity, timestamp monotonicity,
 * impossible speed spikes, and jitter. Never silently discards fixes — returns explicit reasons.
 */
public class GpsPointFilter {

    public static class FilterDecision {
        public final boolean accepted;
        public final boolean isStationary;
        public final String reason;
        public final double distanceFromLastM;
        public final float effectiveSpeedMs;
        public final float effectiveBearingDeg;

        public FilterDecision(boolean accepted, boolean isStationary, String reason,
                              double distanceFromLastM, float effectiveSpeedMs, float effectiveBearingDeg) {
            this.accepted = accepted;
            this.isStationary = isStationary;
            this.reason = reason;
            this.distanceFromLastM = distanceFromLastM;
            this.effectiveSpeedMs = effectiveSpeedMs;
            this.effectiveBearingDeg = effectiveBearingDeg;
        }
    }

    private float accuracyThresholdM;
    private float minDistanceM;
    private float maxSpeedSpikeMs;

    public GpsPointFilter(float accuracyThresholdM, float minDistanceM, float maxSpeedSpikeMs) {
        this.accuracyThresholdM = Math.max(5f, accuracyThresholdM);
        this.minDistanceM = Math.max(0f, minDistanceM);
        this.maxSpeedSpikeMs = Math.max(10f, maxSpeedSpikeMs);
    }

    public void configure(float accuracyThresholdM, float minDistanceM, float maxSpeedSpikeMs) {
        this.accuracyThresholdM = Math.max(5f, accuracyThresholdM);
        this.minDistanceM = Math.max(0f, minDistanceM);
        this.maxSpeedSpikeMs = Math.max(10f, maxSpeedSpikeMs);
    }

    public GpsSignalStatus evaluateSignal(GpsFix fix) {
        if (fix == null) return GpsSignalStatus.SEARCHING;
        if (fix.horizontalAccuracyM <= 0f) return GpsSignalStatus.SEARCHING;
        if (fix.horizontalAccuracyM <= 10f) return GpsSignalStatus.STRONG;
        if (fix.horizontalAccuracyM <= accuracyThresholdM) return GpsSignalStatus.GOOD;
        return GpsSignalStatus.WEAK;
    }

    public FilterDecision evaluate(GpsFix candidate, GpsFix lastAccepted) {
        if (candidate == null) {
            return new FilterDecision(false, false, "null_fix", 0, 0, 0);
        }
        if (!GeoCalculator.isValidCoordinate(candidate.latitude, candidate.longitude)) {
            return new FilterDecision(false, false, "invalid_coord", 0, 0, 0);
        }
        if (candidate.timestampMs <= 0) {
            return new FilterDecision(false, false, "invalid_timestamp", 0, 0, 0);
        }
        if (candidate.horizontalAccuracyM > accuracyThresholdM) {
            return new FilterDecision(false, false, "low_accuracy", 0, 0, 0);
        }

        if (lastAccepted == null) {
            float speed = candidate.hasSpeed && candidate.speedMs >= 0 ? candidate.speedMs : 0f;
            float bearing = candidate.hasBearing ? candidate.bearingDeg : 0f;
            return new FilterDecision(true, false, "first_fix", 0, speed, bearing);
        }

        long deltaMs = candidate.timestampMs - lastAccepted.timestampMs;
        if (deltaMs <= 0) {
            return new FilterDecision(false, false, "non_monotonic_timestamp", 0, 0, 0);
        }

        double distM = GeoCalculator.distanceMeters(
                lastAccepted.latitude, lastAccepted.longitude,
                candidate.latitude, candidate.longitude
        );
        double impliedSpeedMs = GeoCalculator.speedMetersPerSec(distM, deltaMs);

        // Guard against impossible teleport / GPS multipath spikes
        if (impliedSpeedMs > maxSpeedSpikeMs && distM > 20.0) {
            return new FilterDecision(false, false, "speed_spike", distM, 0, 0);
        }

        float effectiveSpeed;
        if (candidate.hasSpeed && candidate.speedMs >= 0f && candidate.speedMs <= maxSpeedSpikeMs) {
            effectiveSpeed = candidate.speedMs;
        } else {
            effectiveSpeed = (float) impliedSpeedMs;
        }

        float bearing;
        if (distM >= 2.0) {
            bearing = candidate.hasBearing && candidate.bearingDeg >= 0f
                    ? candidate.bearingDeg
                    : GeoCalculator.bearingDegrees(
                    lastAccepted.latitude, lastAccepted.longitude,
                    candidate.latitude, candidate.longitude
            );
        } else {
            bearing = lastAccepted.hasBearing ? lastAccepted.bearingDeg : 0f;
        }

        // Preserve stationary points for accurate timing & elevation (do NOT reject as invalid)
        boolean isStationary = distM < minDistanceM && effectiveSpeed < 0.8f;
        return new FilterDecision(true, isStationary, isStationary ? "stationary_ok" : "accepted",
                isStationary ? 0.0 : distM, effectiveSpeed, bearing);
    }
}
