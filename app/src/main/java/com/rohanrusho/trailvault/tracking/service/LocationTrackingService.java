package com.rohanrusho.trailvault.tracking.service;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.rohanrusho.trailvault.TrailVaultApp;
import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.tracking.engine.TrackingEngine;
import com.rohanrusho.trailvault.tracking.model.GpsFix;
import com.rohanrusho.trailvault.tracking.model.GpsSignalStatus;
import com.rohanrusho.trailvault.tracking.model.TrackingSnapshot;
import com.rohanrusho.trailvault.tracking.provider.LocationProvider;
import com.rohanrusho.trailvault.tracking.provider.LocationProviderFactory;
import com.rohanrusho.trailvault.util.AppExecutors;

/**
 * Dedicated foreground service keeping GPS journey recording alive independently of Activity lifecycle.
 * Handles Pause/Resume/Stop notification actions, duplicate-start protection, and process-death recovery.
 */
public class LocationTrackingService extends Service implements LocationProvider.Listener {

    public static final String ACTION_START = "com.rohanrusho.trailvault.action.START";
    public static final String ACTION_PAUSE = "com.rohanrusho.trailvault.action.PAUSE";
    public static final String ACTION_RESUME = "com.rohanrusho.trailvault.action.RESUME";
    public static final String ACTION_STOP = "com.rohanrusho.trailvault.action.STOP";
    public static final String ACTION_DISCARD = "com.rohanrusho.trailvault.action.DISCARD";
    public static final String ACTION_RESTORE = "com.rohanrusho.trailvault.action.RESTORE";

    public static final String EXTRA_JOURNEY_TYPE = "extra_journey_type";
    public static final String EXTRA_JOURNEY_NAME = "extra_journey_name";

    private static volatile boolean isRunning = false;

    private TrackingEngine engine;
    private LocationProvider locationProvider;
    private NotificationManager notificationManager;
    private PowerManager.WakeLock wakeLock;
    private Handler tickHandler;
    private UnitSystem cachedUnits = UnitSystem.METRIC;
    private boolean showNotifStats = true;
    private boolean receivingUpdates = false;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (engine != null && engine.getStatus() == JourneyStatus.RECORDING) {
                engine.tickClock();
                updateNotification();
            }
            if (tickHandler != null && isRunning) {
                tickHandler.postDelayed(this, 1000L);
            }
        }
    };

    public static boolean isServiceRunning() {
        return isRunning;
    }

    public static void startNew(Context context, JourneyType type, String optionalName) {
        Intent i = new Intent(context, LocationTrackingService.class);
        i.setAction(ACTION_START);
        i.putExtra(EXTRA_JOURNEY_TYPE, type != null ? type.name() : JourneyType.MOTORCYCLE.name());
        if (optionalName != null) i.putExtra(EXTRA_JOURNEY_NAME, optionalName);
        ContextCompat.startForegroundService(context, i);
    }

    public static void sendAction(Context context, String action) {
        Intent i = new Intent(context, LocationTrackingService.class);
        i.setAction(action);
        context.startService(i);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        TrailVaultApp app = (TrailVaultApp) getApplication();
        engine = app.getTrackingEngine();
        notificationManager = getSystemService(NotificationManager.class);
        locationProvider = LocationProviderFactory.create(this);
        engine.setActiveProviderName(locationProvider.getName());
        tickHandler = new Handler(Looper.getMainLooper());
        isRunning = true;

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TrailVault::TrackingWakeLock");
            wakeLock.setReferenceCounted(false);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_RESTORE;
        if (action == null) action = ACTION_RESTORE;

        switch (action) {
            case ACTION_START:
                handleStart(intent);
                break;
            case ACTION_PAUSE:
                engine.pauseJourney();
                stopLocationUpdates();
                updateNotification();
                break;
            case ACTION_RESUME:
                engine.resumeJourney();
                startLocationUpdates();
                updateNotification();
                break;
            case ACTION_STOP:
                handleStop();
                break;
            case ACTION_DISCARD:
                engine.discardActiveJourney();
                stopLocationUpdates();
                stopSelfClean();
                break;
            case ACTION_RESTORE:
            default:
                handleRestore();
                break;
        }
        return START_STICKY;
    }

    private void handleStart(Intent intent) {
        // Guard against duplicate recording sessions
        if (engine.getStatus() == JourneyStatus.RECORDING || engine.getStatus() == JourneyStatus.PAUSED) {
            promoteToForeground();
            if (engine.getStatus() == JourneyStatus.RECORDING) startLocationUpdates();
            return;
        }

        String typeName = intent != null ? intent.getStringExtra(EXTRA_JOURNEY_TYPE) : null;
        String name = intent != null ? intent.getStringExtra(EXTRA_JOURNEY_NAME) : null;
        JourneyType type = JourneyType.fromName(typeName);

        loadSettingsAndRun(() -> {
            engine.startNewJourney(type, name);
            promoteToForeground();
            acquireWakeLock();
            startLocationUpdates();
            startTicker();
        });
    }

    private void handleRestore() {
        loadSettingsAndRun(() -> {
            boolean restored = engine.restoreActiveSessionIfAny();
            if (!restored) {
                stopSelfClean();
                return;
            }
            promoteToForeground();
            if (engine.getStatus() == JourneyStatus.RECORDING) {
                acquireWakeLock();
                startLocationUpdates();
            }
            startTicker();
        });
    }

    private void handleStop() {
        stopLocationUpdates();
        engine.stopAndCompleteJourney();
        stopSelfClean();
    }

    private void loadSettingsAndRun(Runnable onReady) {
        TrailVaultApp app = (TrailVaultApp) getApplication();
        AppExecutors.getInstance().db().execute(() -> {
            AppSettingsEntity s = app.getSettingsRepository().getSettingsSync();
            cachedUnits = s.unitSystem;
            showNotifStats = s.showNotificationStats;
            engine.reloadSettings(s);
            AppExecutors.getInstance().runOnMain(onReady);
        });
    }

    private void promoteToForeground() {
        Notification notification = TrackingNotificationHelper.build(
                this, engine.getSnapshot(), cachedUnits, showNotifStats
        );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                    TrackingNotificationHelper.NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            );
        } else {
            startForeground(TrackingNotificationHelper.NOTIFICATION_ID, notification);
        }
    }

    private void updateNotification() {
        if (notificationManager == null) return;
        TrackingSnapshot snap = engine.getSnapshot();
        if (snap.status == JourneyStatus.IDLE) return;
        Notification n = TrackingNotificationHelper.build(this, snap, cachedUnits, showNotifStats);
        notificationManager.notify(TrackingNotificationHelper.NOTIFICATION_ID, n);
    }

    private void startLocationUpdates() {
        if (receivingUpdates) return;
        TrailVaultApp app = (TrailVaultApp) getApplication();
        AppExecutors.getInstance().db().execute(() -> {
            AppSettingsEntity s = app.getSettingsRepository().getSettingsSync();
            AppExecutors.getInstance().runOnMain(() -> {
                if (engine.getStatus() == JourneyStatus.RECORDING && !receivingUpdates) {
                    locationProvider.startUpdates(s.gpsIntervalMs, s.minDistanceM, s.trackingMode, this);
                    receivingUpdates = true;
                }
            });
        });
    }

    private void stopLocationUpdates() {
        if (receivingUpdates) {
            locationProvider.stopUpdates();
            receivingUpdates = false;
        }
    }

    private void startTicker() {
        tickHandler.removeCallbacks(tickRunnable);
        tickHandler.postDelayed(tickRunnable, 1000L);
    }

    private void acquireWakeLock() {
        if (wakeLock != null && !wakeLock.isHeld()) {
            wakeLock.acquire(4 * 60 * 60 * 1000L); // 4h safety cap
        }
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) {
            try {
                wakeLock.release();
            } catch (Exception ignored) {
            }
        }
    }

    private void stopSelfClean() {
        tickHandler.removeCallbacks(tickRunnable);
        stopLocationUpdates();
        releaseWakeLock();
        isRunning = false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onLocationFix(GpsFix fix) {
        engine.onLocationFix(fix);
        updateNotification();
    }

    @Override
    public void onProviderStatusChanged(boolean enabled, String message) {
        if (!enabled) {
            engine.setSignalStatus(GpsSignalStatus.OFF);
        }
    }

    @Override
    public void onDestroy() {
        tickHandler.removeCallbacks(tickRunnable);
        stopLocationUpdates();
        releaseWakeLock();
        isRunning = false;
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
