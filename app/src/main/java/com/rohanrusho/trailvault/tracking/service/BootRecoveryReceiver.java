package com.rohanrusho.trailvault.tracking.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.prefs.PreferencesManager;

/**
 * After reboot or package update, safely restores any unfinished session into PAUSED state
 * without fabricating GPS points.
 */
public class BootRecoveryReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            PreferencesManager prefs = new PreferencesManager(context);
            JourneyStatus status = prefs.getActiveStatus();
            String id = prefs.getActiveJourneyId();
            if (id != null && (status == JourneyStatus.RECORDING || status == JourneyStatus.PAUSED)) {
                // Keep session metadata intact; user resumes transparently inside app
                prefs.setActiveSession(id, JourneyStatus.PAUSED);
            }
        }
    }
}
