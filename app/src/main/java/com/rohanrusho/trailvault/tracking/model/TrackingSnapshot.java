package com.rohanrusho.trailvault.tracking.model;

import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable-style UI snapshot pushed from TrackingEngine to Home, Record, and Notification.
 */
public class TrackingSnapshot {
    public JourneyStatus status = JourneyStatus.IDLE;
    public String journeyId;
    public String journeyName = "";
    public JourneyType journeyType = JourneyType.MOTORCYCLE;

    public long elapsedMs;
    public long movingMs;
    public long pausedMs;
    public long stopMs;

    public double distanceM;
    public float currentSpeedMs;
    public double avgSpeedMs;
    public double movingAvgSpeedMs;
    public double maxSpeedMs;

    public boolean hasAltitude;
    public double currentAltitudeM;
    public double totalAscentM;
    public double totalDescentM;

    public float currentAccuracyM;
    public float currentBearingDeg;
    public boolean hasCurrentLocation;
    public double currentLat;
    public double currentLng;

    public int totalPoints;
    public int acceptedPoints;
    public int rejectedPoints;
    public int stopCount;
    public int bookmarkCount;

    public GpsSignalStatus signalStatus = GpsSignalStatus.SEARCHING;
    public String activeProvider = "—";
    public List<LocationPointEntity> recentRoute = new ArrayList<>();

    public TrackingSnapshot copy() {
        TrackingSnapshot s = new TrackingSnapshot();
        s.status = this.status;
        s.journeyId = this.journeyId;
        s.journeyName = this.journeyName;
        s.journeyType = this.journeyType;
        s.elapsedMs = this.elapsedMs;
        s.movingMs = this.movingMs;
        s.pausedMs = this.pausedMs;
        s.stopMs = this.stopMs;
        s.distanceM = this.distanceM;
        s.currentSpeedMs = this.currentSpeedMs;
        s.avgSpeedMs = this.avgSpeedMs;
        s.movingAvgSpeedMs = this.movingAvgSpeedMs;
        s.maxSpeedMs = this.maxSpeedMs;
        s.hasAltitude = this.hasAltitude;
        s.currentAltitudeM = this.currentAltitudeM;
        s.totalAscentM = this.totalAscentM;
        s.totalDescentM = this.totalDescentM;
        s.currentAccuracyM = this.currentAccuracyM;
        s.currentBearingDeg = this.currentBearingDeg;
        s.hasCurrentLocation = this.hasCurrentLocation;
        s.currentLat = this.currentLat;
        s.currentLng = this.currentLng;
        s.totalPoints = this.totalPoints;
        s.acceptedPoints = this.acceptedPoints;
        s.rejectedPoints = this.rejectedPoints;
        s.stopCount = this.stopCount;
        s.bookmarkCount = this.bookmarkCount;
        s.signalStatus = this.signalStatus;
        s.activeProvider = this.activeProvider;
        s.recentRoute = new ArrayList<>(this.recentRoute);
        return s;
    }
}
