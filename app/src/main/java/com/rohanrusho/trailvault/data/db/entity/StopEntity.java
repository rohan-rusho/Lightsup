package com.rohanrusho.trailvault.data.db.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Stationary period detected automatically or created manually.
 * TrailVault never guesses a stop category automatically.
 */
@Entity(
        tableName = "stops",
        foreignKeys = @ForeignKey(
                entity = JourneyEntity.class,
                parentColumns = "id",
                childColumns = "journeyId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"journeyId", "arrivalTimeMs"})
        }
)
public class StopEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @NonNull
    public String journeyId;

    @NonNull
    public String name = "Stop";

    public String note = "";

    public double latitude;
    public double longitude;
    public long arrivalTimeMs;
    public long departureTimeMs;
    public long durationMs;
    public boolean isAutoDetected;

    public StopEntity(@NonNull String id, @NonNull String journeyId) {
        this.id = id;
        this.journeyId = journeyId;
    }
}
