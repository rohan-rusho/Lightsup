package com.rohanrusho.trailvault.tracking.math;

/**
 * Pure Java geodesic math utilities (works identically on Android and JVM unit tests).
 * Uses Haversine / great-circle formulas for accurate Earth distances and bearings.
 */
public final class GeoCalculator {

    private static final double EARTH_RADIUS_M = 6_371_008.8;

    private GeoCalculator() {}

    public static boolean isValidCoordinate(double lat, double lng) {
        if (Double.isNaN(lat) || Double.isNaN(lng) || Double.isInfinite(lat) || Double.isInfinite(lng)) {
            return false;
        }
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            return false;
        }
        // Reject exact Null Island (0, 0) hardware glitch
        return !(Math.abs(lat) < 1e-7 && Math.abs(lng) < 1e-7);
    }

    /**
     * Geodesic distance in meters between two WGS84 points using Haversine formula.
     */
    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double rLat1 = Math.toRadians(lat1);
        double rLat2 = Math.toRadians(lat2);

        double sinLat = Math.sin(dLat / 2.0);
        double sinLng = Math.sin(dLng / 2.0);
        double a = sinLat * sinLat + Math.cos(rLat1) * Math.cos(rLat2) * sinLng * sinLng;
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0.0, 1.0 - a)));
        return EARTH_RADIUS_M * c;
    }

    /**
     * Initial bearing in degrees [0, 360) from point 1 to point 2.
     */
    public static float bearingDegrees(double lat1, double lng1, double lat2, double lng2) {
        double rLat1 = Math.toRadians(lat1);
        double rLat2 = Math.toRadians(lat2);
        double dLng = Math.toRadians(lng2 - lng1);

        double y = Math.sin(dLng) * Math.cos(rLat2);
        double x = Math.cos(rLat1) * Math.sin(rLat2)
                - Math.sin(rLat1) * Math.cos(rLat2) * Math.cos(dLng);
        double brng = Math.toDegrees(Math.atan2(y, x));
        return (float) ((brng + 360.0) % 360.0);
    }

    /**
     * Fallback speed calculation in m/s from distance (m) and elapsed time (ms).
     */
    public static double speedMetersPerSec(double distanceM, long deltaMs) {
        if (deltaMs <= 0 || distanceM < 0) return 0.0;
        return distanceM / (deltaMs / 1000.0);
    }

    public static String cardinalDirection(float bearingDeg) {
        float b = ((bearingDeg % 360f) + 360f) % 360f;
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int idx = Math.round(b / 45f) % 8;
        return dirs[idx];
    }
}
