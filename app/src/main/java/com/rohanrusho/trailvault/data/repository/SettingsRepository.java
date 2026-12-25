package com.rohanrusho.trailvault.data.repository;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.LiveData;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;
import com.rohanrusho.trailvault.data.model.ThemeMode;
import com.rohanrusho.trailvault.data.prefs.PreferencesManager;
import com.rohanrusho.trailvault.util.AppExecutors;

/**
 * Manages persisted user settings across Room and SharedPreferences.
 */
public class SettingsRepository {

    private final TrailVaultDatabase db;
    private final PreferencesManager prefs;
    private final AppExecutors executors;

    public SettingsRepository(TrailVaultDatabase db, PreferencesManager prefs, AppExecutors executors) {
        this.db = db;
        this.prefs = prefs;
        this.executors = executors;
    }

    public LiveData<AppSettingsEntity> observeSettings() {
        return db.appSettingsDao().observeSettings();
    }

    public AppSettingsEntity getSettingsSync() {
        AppSettingsEntity s = db.appSettingsDao().getSettingsSync();
        if (s == null) {
            s = new AppSettingsEntity();
            db.appSettingsDao().upsert(s);
            prefs.mirrorSettings(s);
        }
        return s;
    }

    public void saveSettings(AppSettingsEntity settings) {
        settings.id = 1;
        settings.updatedAtMs = System.currentTimeMillis();
        prefs.mirrorSettings(settings);
        applyTheme(settings.themeMode);
        executors.db().execute(() -> db.appSettingsDao().upsert(settings));
    }

    public void applyTheme(ThemeMode mode) {
        if (mode == null) mode = ThemeMode.DARK;
        switch (mode) {
            case LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case SYSTEM:
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
}
