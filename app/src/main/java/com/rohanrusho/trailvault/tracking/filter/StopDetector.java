package com.rohanrusho.trailvault.tracking.filter;

import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.tracking.math.GeoCalculator;

import java.util.UUID;

/**
 * Detects stationary periods using configurable radius and minimum duration.
 * Never guesses a stop category automatically.
 */
public class StopDetector {

    private boolean enabled;
    private float radiusM;
    private long minDurationMs;

    private boolean hasAnchor;
    private double anchorLat;
    private double anchorLng;
    private long anchorStartMs;
    private long lastFixMs;
    private StopEntity activeStop;

    public StopDetector(boolean enabled, float radiusM, int minDurationSec) {
        this.enabled = enabled;
        this.radiusM = Math.max(5f, radiusM);
        this.minDurationMs = Math.max(15L, minDurationSec) * 1000L;
    }

    public void configure(boolean enabled, float radiusM, int minDurationSec) {
        this.enabled = enabled;
        this.radiusM = Math.max(5f, radiusM);
        this.minDurationMs = Math.max(15L, minDurationSec) * 1000L;
    }

    public void reset() {
        hasAnchor = false;
        activeStop = null;
        anchorStartMs = 0;
        lastFixMs = 0;
    }

    /**
     * Feeds an accepted fix. Returns a StopEntity when a stop is newly created or updated/finalized.
     */
    public StopEntity onFix(String journeyId, double lat, double lng, long timestampMs) {
        if (!enabled) return null;

        if (!hasAnchor) {
            hasAnchor = true;
            anchorLat = lat;
            anchorLng = lng;
            anchorStartMs = timestampMs;
            lastFixMs = timestampMs;
            return null;
        }

        double dist = GeoCalculator.distanceMeters(anchorLat, anchorLng, lat, lng);
        if (dist <= radiusM) {
            lastFixMs = timestampMs;
            long dwellMs = timestampMs - anchorStartMs;
            if (dwellMs >= minDurationMs) {
                if (activeStop == null) {
                    activeStop = new StopEntity(UUID.randomUUID().toString(), journeyId);
                    activeStop.name = "Stop";
                    activeStop.latitude = anchorLat;
                    activeStop.longitude = anchorLng;
                    activeStop.arrivalTimeMs = anchorStartMs;
                    activeStop.isAutoDetected = true;
                }
                activeStop.departureTimeMs = timestampMs;
                activeStop.durationMs = dwellMs;
                return activeStop;
            }
            return null;
        } else {
            StopEntity finished = null;
            if (activeStop != null) {
                activeStop.departureTimeMs = lastFixMs;
                activeStop.durationMs = Math.max(0L, lastFixMs - activeStop.arrivalTimeMs);
                finished = activeStop;
                activeStop = null;
            }
            anchorLat = lat;
            anchorLng = lng;
            anchorStartMs = timestampMs;
            lastFixMs = timestampMs;
            return finished;
        }
    }

    public StopEntity flushActiveStop() {
        if (activeStop != null) {
            StopEntity s = activeStop;
            activeStop = null;
            return s;
        }
        return null;
    }

    public boolean isCurrentlyStopped() {
        return activeStop != null;
    }
}
