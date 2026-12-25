package com.rohanrusho.trailvault.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.model.DashboardSummary;

import java.util.List;

@Dao
public interface JourneyDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(JourneyEntity journey);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insertIgnore(JourneyEntity journey);

    @Update
    void update(JourneyEntity journey);

    @Delete
    void delete(JourneyEntity journey);

    @Query("DELETE FROM journeys WHERE id = :journeyId")
    void deleteById(String journeyId);

    @Query("DELETE FROM journeys")
    void deleteAll();

    @Query("SELECT * FROM journeys WHERE id = :journeyId LIMIT 1")
    JourneyEntity getByIdSync(String journeyId);

    @Query("SELECT * FROM journeys WHERE id = :journeyId LIMIT 1")
    LiveData<JourneyEntity> observeById(String journeyId);

    @Query("SELECT * FROM journeys WHERE status = 'RECORDING' OR status = 'PAUSED' ORDER BY startTimeMs DESC LIMIT 1")
    JourneyEntity getActiveJourneySync();

    @Query("SELECT * FROM journeys WHERE status = 'COMPLETED' ORDER BY startTimeMs DESC")
    LiveData<List<JourneyEntity>> observeCompletedJourneys();

    @Query("SELECT * FROM journeys WHERE status = 'COMPLETED' ORDER BY startTimeMs DESC")
    List<JourneyEntity> getCompletedJourneysSync();

    @Query("SELECT * FROM journeys ORDER BY startTimeMs DESC")
    List<JourneyEntity> getAllSync();

    @Query("SELECT * FROM journeys WHERE status = 'COMPLETED' ORDER BY startTimeMs DESC LIMIT :limit")
    LiveData<List<JourneyEntity>> observeRecent(int limit);

    @Query("SELECT * FROM journeys WHERE status = 'COMPLETED' ORDER BY startTimeMs DESC LIMIT :limit OFFSET :offset")
    List<JourneyEntity> getCompletedPagedSync(int limit, int offset);

    @Query("SELECT COUNT(*) as totalJourneys, " +
            "COALESCE(SUM(totalDistanceM), 0) as totalDistanceM, " +
            "COALESCE(SUM(totalDurationMs), 0) as totalDurationMs, " +
            "COALESCE(SUM(acceptedPointCount), 0) as totalPoints " +
            "FROM journeys WHERE status = 'COMPLETED'")
    LiveData<DashboardSummary> observeDashboardSummary();

    @Query("SELECT * FROM journeys WHERE status = 'COMPLETED' AND startTimeMs >= :fromMs AND startTimeMs <= :toMs ORDER BY startTimeMs DESC")
    List<JourneyEntity> getCompletedInRangeSync(long fromMs, long toMs);

    @Query("SELECT COUNT(*) FROM journeys WHERE id = :journeyId")
    int countByIdSync(String journeyId);

    @Query("UPDATE journeys SET isFavorite = :favorite, updatedAtMs = :updatedAtMs WHERE id = :journeyId")
    void setFavorite(String journeyId, boolean favorite, long updatedAtMs);
}
