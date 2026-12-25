package com.rohanrusho.trailvault.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.rohanrusho.trailvault.data.db.entity.StopEntity;

import java.util.List;

@Dao
public interface StopDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(StopEntity stop);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<StopEntity> stops);

    @Update
    void update(StopEntity stop);

    @Delete
    void delete(StopEntity stop);

    @Query("SELECT * FROM stops WHERE journeyId = :journeyId ORDER BY arrivalTimeMs ASC")
    List<StopEntity> getForJourneySync(String journeyId);

    @Query("SELECT * FROM stops WHERE journeyId = :journeyId ORDER BY arrivalTimeMs ASC")
    LiveData<List<StopEntity>> observeForJourney(String journeyId);

    @Query("SELECT * FROM stops ORDER BY arrivalTimeMs ASC")
    List<StopEntity> getAllSync();

    @Query("DELETE FROM stops")
    void deleteAll();
}
