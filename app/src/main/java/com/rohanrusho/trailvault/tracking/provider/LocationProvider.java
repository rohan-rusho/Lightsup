package com.rohanrusho.trailvault.tracking.provider;

import com.rohanrusho.trailvault.data.model.TrackingMode;
import com.rohanrusho.trailvault.tracking.model.GpsFix;

/**
 * Provider abstraction allowing seamless fallback between Google Play Services
 * Fused Location Provider and native Android LocationManager.
 */
public interface LocationProvider {

    interface Listener {
        void onLocationFix(GpsFix fix);
        void onProviderStatusChanged(boolean enabled, String message);
    }

    String getName();

    void startUpdates(long intervalMs, float minDistanceM, TrackingMode mode, Listener listener);

    void stopUpdates();
}
