package com.rohanrusho.trailvault.data.db.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.ThemeMode;
import com.rohanrusho.trailvault.data.model.TrackingMode;
import com.rohanrusho.trailvault.data.model.UnitSystem;

/**
 * Single-row local settings entity persisted in Room and mirrored in SharedPreferences
 * for fast foreground service startup.
 */
@Entity(tableName = "app_settings")
public class AppSettingsEntity {

    @PrimaryKey
    public int id = 1;

    @NonNull
    public ThemeMode themeMode = ThemeMode.DARK;

    @NonNull
    public UnitSystem unitSystem = UnitSystem.METRIC;

    @NonNull
    public TrackingMode trackingMode = TrackingMode.HIGH_ACCURACY;

    @NonNull
    public JourneyType defaultJourneyType = JourneyType.MOTORCYCLE;

    public long gpsIntervalMs = 2000L;
    public float minDistanceM = 3.0f;
    public float accuracyThresholdM = 25.0f;
    public float maxSpeedSpikeMs = 85.0f; // ~306 km/h impossible jump guard
    public float elevationSmoothingAlpha = 0.25f;
    public float elevationHysteresisM = 2.5f;

    public boolean autoStopEnabled = true;
    public float autoStopRadiusM = 18.0f;
    public int autoStopDurationSec = 120;

    public boolean showNotificationStats = true;
    public String userDisplayName = "Explorer";
    public long updatedAtMs;

    public AppSettingsEntity() {
        this.updatedAtMs = System.currentTimeMillis();
    }
}
