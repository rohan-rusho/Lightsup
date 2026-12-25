package com.rohanrusho.trailvault.util;

import com.rohanrusho.trailvault.data.model.UnitSystem;

import java.util.Locale;

/**
 * Formats distances, speeds, elevations, durations, and coordinates according to user units.
 */
public final class UnitFormatter {

    private static final double M_TO_MI = 0.000621371192;
    private static final double M_TO_FT = 3.280839895;
    private static final double MS_TO_KMH = 3.6;
    private static final double MS_TO_MPH = 2.23693629;

    private UnitFormatter() {}

    public static String formatDistance(double meters, UnitSystem units) {
        if (meters < 0) meters = 0;
        if (units == UnitSystem.IMPERIAL) {
            double miles = meters * M_TO_MI;
            if (miles < 0.2) {
                return String.format(Locale.US, "%.0f ft", meters * M_TO_FT);
            }
            return String.format(Locale.US, "%.2f mi", miles);
        } else {
            if (meters < 1000.0) {
                return String.format(Locale.US, "%.0f m", meters);
            }
            return String.format(Locale.US, "%.2f km", meters / 1000.0);
        }
    }

    public static String formatDistanceValueOnly(double meters, UnitSystem units) {
        if (meters < 0) meters = 0;
        if (units == UnitSystem.IMPERIAL) {
            return String.format(Locale.US, "%.2f", meters * M_TO_MI);
        }
        return String.format(Locale.US, "%.2f", meters / 1000.0);
    }

    public static String getDistanceUnit(UnitSystem units) {
        return units == UnitSystem.IMPERIAL ? "mi" : "km";
    }

    public static String formatSpeed(double metersPerSec, UnitSystem units) {
        if (metersPerSec < 0) metersPerSec = 0;
        if (units == UnitSystem.IMPERIAL) {
            return String.format(Locale.US, "%.1f mph", metersPerSec * MS_TO_MPH);
        }
        return String.format(Locale.US, "%.1f km/h", metersPerSec * MS_TO_KMH);
    }

    public static String formatSpeedNumber(double metersPerSec, UnitSystem units) {
        if (metersPerSec < 0) metersPerSec = 0;
        double val = units == UnitSystem.IMPERIAL ? metersPerSec * MS_TO_MPH : metersPerSec * MS_TO_KMH;
        return String.format(Locale.US, "%.1f", val);
    }

    public static String getSpeedUnit(UnitSystem units) {
        return units == UnitSystem.IMPERIAL ? "mph" : "km/h";
    }

    public static String formatAltitude(double meters, UnitSystem units) {
        if (units == UnitSystem.IMPERIAL) {
            return String.format(Locale.US, "%.0f ft", meters * M_TO_FT);
        }
        return String.format(Locale.US, "%.0f m", meters);
    }

    public static String formatDuration(long durationMs) {
        if (durationMs < 0) durationMs = 0;
        long totalSec = durationMs / 1000L;
        long hours = totalSec / 3600L;
        long minutes = (totalSec % 3600L) / 60L;
        long seconds = totalSec % 60L;
        if (hours > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }

    public static String formatDurationHuman(long durationMs) {
        if (durationMs < 0) durationMs = 0;
        long totalMin = durationMs / 60000L;
        long hours = totalMin / 60L;
        long mins = totalMin % 60L;
        if (hours > 0) {
            return String.format(Locale.US, "%dh %02dm", hours, mins);
        }
        if (mins > 0) {
            return String.format(Locale.US, "%dm", mins);
        }
        return String.format(Locale.US, "%ds", durationMs / 1000L);
    }

    public static String formatCoords(double lat, double lng) {
        return String.format(Locale.US, "%.5f, %.5f", lat, lng);
    }

    public static String formatAccuracy(float accuracyM, UnitSystem units) {
        if (accuracyM <= 0f) return "—";
        if (units == UnitSystem.IMPERIAL) {
            return String.format(Locale.US, "±%.0f ft", accuracyM * M_TO_FT);
        }
        return String.format(Locale.US, "±%.0f m", accuracyM);
    }

    public static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0));
    }

    public static double toDisplayDistanceUnit(double meters, UnitSystem units) {
        return units == UnitSystem.IMPERIAL ? meters * M_TO_MI : meters / 1000.0;
    }

    public static double toDisplaySpeedUnit(double ms, UnitSystem units) {
        return units == UnitSystem.IMPERIAL ? ms * MS_TO_MPH : ms * MS_TO_KMH;
    }

    public static double toDisplayAltitudeUnit(double meters, UnitSystem units) {
        return units == UnitSystem.IMPERIAL ? meters * M_TO_FT : meters;
    }
}
