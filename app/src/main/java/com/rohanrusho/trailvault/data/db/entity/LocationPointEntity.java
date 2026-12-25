package com.rohanrusho.trailvault.data.db.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Individual GPS fix belonging to a journey.
 * Both accepted and rejected fixes are preserved with rejectReason for transparency.
 */
@Entity(
        tableName = "location_points",
        foreignKeys = @ForeignKey(
                entity = JourneyEntity.class,
                parentColumns = "id",
                childColumns = "journeyId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"journeyId", "timestampMs"}),
                @Index(value = {"journeyId", "isAccepted"})
        }
)
public class LocationPointEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String journeyId;

    public int sequence;
    public double latitude;
    public double longitude;

    public boolean hasAltitude;
    public double altitudeM;
    public double smoothedAltitudeM;

    public float horizontalAccuracyM;
    public boolean hasVerticalAccuracy;
    public float verticalAccuracyM;

    public boolean hasSpeed;
    public float speedMs;

    public boolean hasBearing;
    public float bearingDeg;

    public long timestampMs;
    public long elapsedMs;

    public boolean isAccepted;
    public String rejectReason;
    public String provider;
    public boolean isRawStationary;

    public LocationPointEntity(@NonNull String journeyId) {
        this.journeyId = journeyId;
        this.isAccepted = true;
        this.rejectReason = "";
        this.provider = "gps";
    }
}
