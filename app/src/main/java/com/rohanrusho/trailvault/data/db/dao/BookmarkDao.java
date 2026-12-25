package com.rohanrusho.trailvault.data.db.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;

import java.util.List;

@Dao
public interface BookmarkDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(BookmarkEntity bookmark);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<BookmarkEntity> bookmarks);

    @Update
    void update(BookmarkEntity bookmark);

    @Delete
    void delete(BookmarkEntity bookmark);

    @Query("SELECT * FROM bookmarks WHERE journeyId = :journeyId ORDER BY timestampMs ASC")
    List<BookmarkEntity> getForJourneySync(String journeyId);

    @Query("SELECT * FROM bookmarks WHERE journeyId = :journeyId ORDER BY timestampMs ASC")
    LiveData<List<BookmarkEntity>> observeForJourney(String journeyId);

    @Query("SELECT * FROM bookmarks ORDER BY timestampMs ASC")
    List<BookmarkEntity> getAllSync();

    @Query("DELETE FROM bookmarks")
    void deleteAll();
}
