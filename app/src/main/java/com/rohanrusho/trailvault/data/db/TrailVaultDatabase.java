package com.rohanrusho.trailvault.data.db;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.rohanrusho.trailvault.data.db.dao.AppSettingsDao;
import com.rohanrusho.trailvault.data.db.dao.BookmarkDao;
import com.rohanrusho.trailvault.data.db.dao.JourneyDao;
import com.rohanrusho.trailvault.data.db.dao.JourneyNoteDao;
import com.rohanrusho.trailvault.data.db.dao.LocationPointDao;
import com.rohanrusho.trailvault.data.db.dao.StopDao;
import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;

/**
 * TrailVault local SQLite database powered by Room.
 * Schema is exported to app/schemas for migration verification.
 */
@Database(
        entities = {
                JourneyEntity.class,
                LocationPointEntity.class,
                StopEntity.class,
                BookmarkEntity.class,
                JourneyNoteEntity.class,
                AppSettingsEntity.class
        },
        version = 1,
        exportSchema = true
)
@TypeConverters(Converters.class)
public abstract class TrailVaultDatabase extends RoomDatabase {

    public static final String DATABASE_NAME = "trailvault.db";
    public static final int SCHEMA_VERSION = 1;

    private static volatile TrailVaultDatabase INSTANCE;

    public abstract JourneyDao journeyDao();
    public abstract LocationPointDao locationPointDao();
    public abstract StopDao stopDao();
    public abstract BookmarkDao bookmarkDao();
    public abstract JourneyNoteDao journeyNoteDao();
    public abstract AppSettingsDao appSettingsDao();

    /**
     * Future migrations are registered here. Never use destructive fallback in production.
     */
    public static final Migration[] MIGRATIONS = new Migration[]{
            // Example placeholder for future schema upgrades: MIGRATION_1_2
    };

    public static TrailVaultDatabase getInstance(@NonNull Context context) {
        if (INSTANCE == null) {
            synchronized (TrailVaultDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    TrailVaultDatabase.class,
                                    DATABASE_NAME
                            )
                            .addCallback(new Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    db.execSQL("INSERT OR IGNORE INTO app_settings " +
                                            "(id, themeMode, unitSystem, trackingMode, defaultJourneyType, " +
                                            "gpsIntervalMs, minDistanceM, accuracyThresholdM, maxSpeedSpikeMs, " +
                                            "elevationSmoothingAlpha, elevationHysteresisM, autoStopEnabled, " +
                                            "autoStopRadiusM, autoStopDurationSec, showNotificationStats, userDisplayName, updatedAtMs) " +
                                            "VALUES (1, 'DARK', 'METRIC', 'HIGH_ACCURACY', 'MOTORCYCLE', " +
                                            "2000, 3.0, 25.0, 85.0, 0.25, 2.5, 1, 18.0, 120, 1, 'Explorer', " +
                                            System.currentTimeMillis() + ")");
                                }
                            })
                            .addMigrations(MIGRATIONS)
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    public static void setInstanceForTesting(TrailVaultDatabase db) {
        INSTANCE = db;
    }
}
