package com.rohanrusho.trailvault.tracking.provider;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.os.Build;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationAvailability;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.rohanrusho.trailvault.data.model.TrackingMode;
import com.rohanrusho.trailvault.tracking.model.GpsFix;

/**
 * Google Play Services Fused Location Provider implementation.
 */
public class FusedLocationProviderImpl implements LocationProvider {

    private final FusedLocationProviderClient client;
    private LocationCallback callback;

    public FusedLocationProviderImpl(Context context) {
        this.client = LocationServices.getFusedLocationProviderClient(context.getApplicationContext());
    }

    @Override
    public String getName() {
        return "Fused Location";
    }

    @SuppressLint("MissingPermission")
    @Override
    public void startUpdates(long intervalMs, float minDistanceM, TrackingMode mode, Listener listener) {
        stopUpdates();
        int priority;
        if (mode == TrackingMode.BATTERY_SAVER) {
            priority = Priority.PRIORITY_LOW_POWER;
        } else if (mode == TrackingMode.BALANCED) {
            priority = Priority.PRIORITY_BALANCED_POWER_ACCURACY;
        } else {
            priority = Priority.PRIORITY_HIGH_ACCURACY;
        }

        // Request at interval without dropping stationary elevation/time fixes
        LocationRequest request = new LocationRequest.Builder(priority, Math.max(1000L, intervalMs))
                .setMinUpdateIntervalMillis(Math.max(500L, intervalMs / 2L))
                .setWaitForAccurateLocation(false)
                .build();

        callback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                for (Location loc : result.getLocations()) {
                    if (loc == null) continue;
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
                            "fused"
                    );
                    listener.onLocationFix(fix);
                }
            }

            @Override
            public void onLocationAvailability(@NonNull LocationAvailability availability) {
                listener.onProviderStatusChanged(
                        availability.isLocationAvailable(),
                        availability.isLocationAvailable() ? "Fused location available" : "Waiting for GPS signal"
                );
            }
        };

        try {
            client.requestLocationUpdates(request, callback, Looper.getMainLooper());
        } catch (SecurityException e) {
            listener.onProviderStatusChanged(false, "Location permission missing");
        }
    }

    @Override
    public void stopUpdates() {
        if (callback != null) {
            client.removeLocationUpdates(callback);
            callback = null;
        }
    }
}
