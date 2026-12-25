package com.rohanrusho.trailvault.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;

@Dao
public interface AppSettingsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(AppSettingsEntity settings);

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    AppSettingsEntity getSettingsSync();

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    LiveData<AppSettingsEntity> observeSettings();
}
