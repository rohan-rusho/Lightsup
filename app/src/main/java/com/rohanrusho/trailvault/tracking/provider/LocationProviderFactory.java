package com.rohanrusho.trailvault.tracking.provider;

import android.content.Context;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;

/**
 * Picks Fused Location Provider when Google Play Services is available;
 * gracefully falls back to Android's native LocationManager otherwise.
 */
public final class LocationProviderFactory {

    private LocationProviderFactory() {}

    public static LocationProvider create(Context context) {
        try {
            int status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context);
            if (status == ConnectionResult.SUCCESS) {
                return new FusedLocationProviderImpl(context);
            }
        } catch (Throwable ignored) {
            // Fall through to native LocationManager
        }
        return new LegacyLocationManagerImpl(context);
    }

    public static boolean isPlayServicesAvailable(Context context) {
        try {
            return GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
                    == ConnectionResult.SUCCESS;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
