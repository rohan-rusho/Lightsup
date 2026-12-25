package com.rohanrusho.trailvault.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;

import java.util.List;

@Dao
public interface LocationPointDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(LocationPointEntity point);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<LocationPointEntity> points);

    @Query("SELECT * FROM location_points WHERE journeyId = :journeyId ORDER BY sequence ASC, timestampMs ASC")
    List<LocationPointEntity> getAllForJourneySync(String journeyId);

    @Query("SELECT * FROM location_points WHERE journeyId = :journeyId AND isAccepted = 1 ORDER BY sequence ASC, timestampMs ASC")
    List<LocationPointEntity> getAcceptedForJourneySync(String journeyId);

    @Query("SELECT * FROM location_points WHERE journeyId = :journeyId AND isAccepted = 1 ORDER BY sequence ASC, timestampMs ASC")
    LiveData<List<LocationPointEntity>> observeAcceptedForJourney(String journeyId);

    @Query("SELECT * FROM location_points WHERE journeyId = :journeyId AND isAccepted = 1 ORDER BY sequence DESC, timestampMs DESC LIMIT 1")
    LocationPointEntity getLastAcceptedPointSync(String journeyId);

    @Query("SELECT COUNT(*) FROM location_points WHERE journeyId = :journeyId")
    int getPointCountSync(String journeyId);

    @Query("DELETE FROM location_points WHERE journeyId = :journeyId")
    void deleteForJourney(String journeyId);

    @Query("DELETE FROM location_points")
    void deleteAll();

    @Query("SELECT * FROM location_points ORDER BY journeyId ASC, sequence ASC, timestampMs ASC")
    List<LocationPointEntity> getAllPointsSync();
}
