package com.rohanrusho.trailvault.data.db.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.rohanrusho.trailvault.data.model.BookmarkCategory;

/**
 * User-created point of interest during or after a journey.
 */
@Entity(
        tableName = "bookmarks",
        foreignKeys = @ForeignKey(
                entity = JourneyEntity.class,
                parentColumns = "id",
                childColumns = "journeyId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"journeyId", "timestampMs"})
        }
)
public class BookmarkEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @NonNull
    public String journeyId;

    @NonNull
    public String title = "Bookmark";

    @NonNull
    public BookmarkCategory category = BookmarkCategory.CUSTOM;

    public String note = "";

    public double latitude;
    public double longitude;
    public boolean hasAltitude;
    public double altitudeM;
    public long timestampMs;

    public BookmarkEntity(@NonNull String id, @NonNull String journeyId) {
        this.id = id;
        this.journeyId = journeyId;
        this.timestampMs = System.currentTimeMillis();
    }
}
