package com.rohanrusho.trailvault.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;

import java.util.List;

@Dao
public interface JourneyNoteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(JourneyNoteEntity note);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<JourneyNoteEntity> notes);

    @Update
    void update(JourneyNoteEntity note);

    @Delete
    void delete(JourneyNoteEntity note);

    @Query("SELECT * FROM journey_notes WHERE journeyId = :journeyId ORDER BY createdAtMs DESC")
    List<JourneyNoteEntity> getForJourneySync(String journeyId);

    @Query("SELECT * FROM journey_notes WHERE journeyId = :journeyId ORDER BY createdAtMs DESC")
    LiveData<List<JourneyNoteEntity>> observeForJourney(String journeyId);

    @Query("SELECT * FROM journey_notes ORDER BY createdAtMs DESC")
    List<JourneyNoteEntity> getAllSync();

    @Query("DELETE FROM journey_notes")
    void deleteAll();
}
