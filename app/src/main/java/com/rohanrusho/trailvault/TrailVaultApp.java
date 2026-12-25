package com.rohanrusho.trailvault;

import android.app.Application;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.prefs.PreferencesManager;
import com.rohanrusho.trailvault.data.repository.JourneyRepository;
import com.rohanrusho.trailvault.data.repository.SettingsRepository;
import com.rohanrusho.trailvault.data.repository.StatisticsRepository;
import com.rohanrusho.trailvault.tracking.engine.TrackingEngine;
import com.rohanrusho.trailvault.tracking.service.TrackingNotificationHelper;
import com.rohanrusho.trailvault.util.AppExecutors;

/**
 * Application entry point and lightweight service locator (zero DI framework bloat).
 */
public class TrailVaultApp extends Application {

    private TrailVaultDatabase database;
    private PreferencesManager preferencesManager;
    private JourneyRepository journeyRepository;
    private SettingsRepository settingsRepository;
    private StatisticsRepository statisticsRepository;
    private TrackingEngine trackingEngine;

    @Override
    public void onCreate() {
        super.onCreate();
        AppExecutors executors = AppExecutors.getInstance();
        preferencesManager = new PreferencesManager(this);
        database = TrailVaultDatabase.getInstance(this);
        journeyRepository = new JourneyRepository(database, executors);
        settingsRepository = new SettingsRepository(database, preferencesManager, executors);
        statisticsRepository = new StatisticsRepository(database);
        trackingEngine = new TrackingEngine(database, preferencesManager, executors);

        settingsRepository.applyTheme(preferencesManager.getThemeMode());
        TrackingNotificationHelper.ensureChannel(this);

        // Restore unfinished active session metadata asynchronously so UI stays accurate
        executors.db().execute(() -> {
            trackingEngine.reloadSettings(settingsRepository.getSettingsSync());
            trackingEngine.restoreActiveSessionIfAny();
        });
    }

    public TrailVaultDatabase getDatabase() { return database; }
    public PreferencesManager getPreferencesManager() { return preferencesManager; }
    public JourneyRepository getJourneyRepository() { return journeyRepository; }
    public SettingsRepository getSettingsRepository() { return settingsRepository; }
    public StatisticsRepository getStatisticsRepository() { return statisticsRepository; }
    public TrackingEngine getTrackingEngine() { return trackingEngine; }
}
