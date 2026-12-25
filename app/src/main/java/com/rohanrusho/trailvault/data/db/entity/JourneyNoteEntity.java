package com.rohanrusho.trailvault.data.db.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Freeform note attached to a journey.
 */
@Entity(
        tableName = "journey_notes",
        foreignKeys = @ForeignKey(
                entity = JourneyEntity.class,
                parentColumns = "id",
                childColumns = "journeyId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"journeyId", "createdAtMs"})
        }
)
public class JourneyNoteEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @NonNull
    public String journeyId;

    @NonNull
    public String title = "";

    @NonNull
    public String content = "";

    public long createdAtMs;
    public long updatedAtMs;

    public JourneyNoteEntity(@NonNull String id, @NonNull String journeyId) {
        this.id = id;
        this.journeyId = journeyId;
        long now = System.currentTimeMillis();
        this.createdAtMs = now;
        this.updatedAtMs = now;
    }
}
