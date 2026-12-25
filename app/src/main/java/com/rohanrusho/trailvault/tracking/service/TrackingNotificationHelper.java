package com.rohanrusho.trailvault.tracking.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.tracking.model.TrackingSnapshot;
import com.rohanrusho.trailvault.ui.MainActivity;
import com.rohanrusho.trailvault.util.UnitFormatter;

/**
 * Builds the persistent foreground notification showing live distance, duration, speed,
 * and Pause/Resume + Stop actions.
 */
public final class TrackingNotificationHelper {

    public static final String CHANNEL_ID = "trailvault_tracking";
    public static final int NOTIFICATION_ID = 1001;

    private TrackingNotificationHelper() {}

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm == null) return;
            NotificationChannel existing = nm.getNotificationChannel(CHANNEL_ID);
            if (existing == null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notif_channel_tracking),
                        NotificationManager.IMPORTANCE_LOW
                );
                ch.setDescription(context.getString(R.string.notif_channel_tracking_desc));
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
    }

    public static Notification build(Context context, TrackingSnapshot snap, UnitSystem units, boolean showStats) {
        ensureChannel(context);

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_RECORD);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        boolean paused = snap != null && snap.status == JourneyStatus.PAUSED;
        String title = context.getString(paused ? R.string.notif_paused_title : R.string.notif_recording_title);
        String body;
        if (snap != null && showStats) {
            body = UnitFormatter.formatDistance(snap.distanceM, units)
                    + "  ·  " + UnitFormatter.formatDuration(snap.elapsedMs)
                    + "  ·  " + UnitFormatter.formatSpeed(snap.currentSpeedMs, units);
        } else {
            body = paused ? "Tap to resume recording" : "Recording GPS journey offline";
        }

        Intent toggleIntent = new Intent(context, LocationTrackingService.class);
        toggleIntent.setAction(paused ? LocationTrackingService.ACTION_RESUME : LocationTrackingService.ACTION_PAUSE);
        PendingIntent togglePi = PendingIntent.getService(
                context, 1, toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent stopIntent = new Intent(context, LocationTrackingService.class);
        stopIntent.setAction(LocationTrackingService.ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(
                context, 2, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_record)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(contentPi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(paused ? R.drawable.ic_play : R.drawable.ic_pause,
                        context.getString(paused ? R.string.action_resume : R.string.action_pause), togglePi)
                .addAction(R.drawable.ic_stop, context.getString(R.string.action_stop), stopPi)
                .build();
    }
}
