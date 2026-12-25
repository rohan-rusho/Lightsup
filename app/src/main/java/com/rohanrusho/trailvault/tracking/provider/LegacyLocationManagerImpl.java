package com.rohanrusho.trailvault.tracking.provider;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.rohanrusho.trailvault.data.model.TrackingMode;
import com.rohanrusho.trailvault.tracking.model.GpsFix;

/**
 * Pure Android LocationManager fallback for devices without Google Play Services.
 */
public class LegacyLocationManagerImpl implements LocationProvider {

    private final LocationManager locationManager;
    private LocationListener locationListener;

    public LegacyLocationManagerImpl(Context context) {
        this.locationManager = (LocationManager) context.getApplicationContext()
                .getSystemService(Context.LOCATION_SERVICE);
    }

    @Override
    public String getName() {
        return "Android GPS";
    }

    @SuppressLint("MissingPermission")
    @Override
    public void startUpdates(long intervalMs, float minDistanceM, TrackingMode mode, Listener listener) {
        stopUpdates();
        if (locationManager == null) {
            listener.onProviderStatusChanged(false, "LocationManager unavailable");
            return;
        }

        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location loc) {
                boolean hasVAcc = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && loc.hasVerticalAccuracy();
                float vAcc = hasVAcc ? loc.getVerticalAccuracyMeters() : 0f;
                GpsFix fix = new GpsFix(
                        loc.getLatitude(),
                        loc.getLongitude(),
                        loc.hasAltitude(),
                        loc.getAltitude(),
                        loc.getAccuracy(),
                        hasVAcc,
                        vAcc,
                        loc.hasSpeed(),
                        loc.getSpeed(),
                        loc.hasBearing(),
                        loc.getBearing(),
                        loc.getTime(),
                        loc.getProvider() != null ? loc.getProvider() : "gps"
                );
                listener.onLocationFix(fix);
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {
                listener.onProviderStatusChanged(true, provider + " enabled");
            }

            @Override
            public void onProviderDisabled(@NonNull String provider) {
                listener.onProviderStatusChanged(false, provider + " disabled");
            }

            @Override
            @SuppressWarnings("deprecation")
            public void onStatusChanged(String provider, int status, Bundle extras) {
                // Deprecated on API 29+
            }
        };

        try {
            boolean registered = false;
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        Math.max(1000L, intervalMs),
                        0f,
                        locationListener,
                        Looper.getMainLooper()
                );
                registered = true;
            }
            if (mode != TrackingMode.HIGH_ACCURACY && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        Math.max(2000L, intervalMs),
                        0f,
                        locationListener,
                        Looper.getMainLooper()
                );
                registered = true;
            }
            if (!registered) {
                listener.onProviderStatusChanged(false, "GPS provider is turned off");
            }
        } catch (SecurityException e) {
            listener.onProviderStatusChanged(false, "Location permission missing");
        }
    }

    @Override
    public void stopUpdates() {
        if (locationManager != null && locationListener != null) {
            try {
                locationManager.removeUpdates(locationListener);
            } catch (Exception ignored) {
            }
            locationListener = null;
        }
    }
}
