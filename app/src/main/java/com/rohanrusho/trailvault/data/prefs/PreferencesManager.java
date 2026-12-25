package com.rohanrusho.trailvault.data.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.ThemeMode;
import com.rohanrusho.trailvault.data.model.TrackingMode;
import com.rohanrusho.trailvault.data.model.UnitSystem;

/**
 * Fast SharedPreferences mirror for active tracking session recovery and startup settings.
 */
public class PreferencesManager {

    private static final String PREFS_NAME = "trailvault_prefs";

    private static final String KEY_ACTIVE_JOURNEY_ID = "active_journey_id";
    private static final String KEY_ACTIVE_STATUS = "active_status";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_UNIT_SYSTEM = "unit_system";
    private static final String KEY_TRACKING_MODE = "tracking_mode";
    private static final String KEY_DEFAULT_TYPE = "default_journey_type";
    private static final String KEY_GPS_INTERVAL_MS = "gps_interval_ms";
    private static final String KEY_MIN_DISTANCE_M = "min_distance_m";
    private static final String KEY_ACCURACY_THRESHOLD_M = "accuracy_threshold_m";
    private static final String KEY_AUTO_STOP_ENABLED = "auto_stop_enabled";
    private static final String KEY_NOTIF_STATS = "notif_stats";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_SEEN_PERMISSION_EDU = "seen_permission_edu";

    private final SharedPreferences prefs;

    public PreferencesManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void setActiveSession(String journeyId, JourneyStatus status) {
        prefs.edit()
                .putString(KEY_ACTIVE_JOURNEY_ID, journeyId)
                .putString(KEY_ACTIVE_STATUS, status == null ? JourneyStatus.IDLE.name() : status.name())
                .apply();
    }

    public void clearActiveSession() {
        prefs.edit()
                .remove(KEY_ACTIVE_JOURNEY_ID)
                .putString(KEY_ACTIVE_STATUS, JourneyStatus.IDLE.name())
                .apply();
    }

    public String getActiveJourneyId() {
        return prefs.getString(KEY_ACTIVE_JOURNEY_ID, null);
    }

    public JourneyStatus getActiveStatus() {
        String s = prefs.getString(KEY_ACTIVE_STATUS, JourneyStatus.IDLE.name());
        try {
            return JourneyStatus.valueOf(s);
        } catch (IllegalArgumentException e) {
            return JourneyStatus.IDLE;
        }
    }

    public void mirrorSettings(AppSettingsEntity s) {
        prefs.edit()
                .putString(KEY_THEME_MODE, s.themeMode.name())
                .putString(KEY_UNIT_SYSTEM, s.unitSystem.name())
                .putString(KEY_TRACKING_MODE, s.trackingMode.name())
                .putString(KEY_DEFAULT_TYPE, s.defaultJourneyType.name())
                .putLong(KEY_GPS_INTERVAL_MS, s.gpsIntervalMs)
                .putFloat(KEY_MIN_DISTANCE_M, s.minDistanceM)
                .putFloat(KEY_ACCURACY_THRESHOLD_M, s.accuracyThresholdM)
                .putBoolean(KEY_AUTO_STOP_ENABLED, s.autoStopEnabled)
                .putBoolean(KEY_NOTIF_STATS, s.showNotificationStats)
                .putString(KEY_DISPLAY_NAME, s.userDisplayName)
                .apply();
    }

    public ThemeMode getThemeMode() {
        try {
            return ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name()));
        } catch (IllegalArgumentException e) {
            return ThemeMode.DARK;
        }
    }

    public UnitSystem getUnitSystem() {
        try {
            return UnitSystem.valueOf(prefs.getString(KEY_UNIT_SYSTEM, UnitSystem.METRIC.name()));
        } catch (IllegalArgumentException e) {
            return UnitSystem.METRIC;
        }
    }

    public TrackingMode getTrackingMode() {
        try {
            return TrackingMode.valueOf(prefs.getString(KEY_TRACKING_MODE, TrackingMode.HIGH_ACCURACY.name()));
        } catch (IllegalArgumentException e) {
            return TrackingMode.HIGH_ACCURACY;
        }
    }

    public JourneyType getDefaultJourneyType() {
        return JourneyType.fromName(prefs.getString(KEY_DEFAULT_TYPE, JourneyType.MOTORCYCLE.name()));
    }

    public String getDisplayName() {
        return prefs.getString(KEY_DISPLAY_NAME, "Explorer");
    }

    public boolean hasSeenPermissionEducation() {
        return prefs.getBoolean(KEY_SEEN_PERMISSION_EDU, false);
    }

    public void setSeenPermissionEducation(boolean seen) {
        prefs.edit().putBoolean(KEY_SEEN_PERMISSION_EDU, seen).apply();
    }
}
