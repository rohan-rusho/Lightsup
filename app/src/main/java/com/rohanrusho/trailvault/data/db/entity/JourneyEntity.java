package com.rohanrusho.trailvault.data.db.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;

/**
 * Primary journey metadata and aggregated metrics.
 */
@Entity(
        tableName = "journeys",
        indices = {
                @Index("startTimeMs"),
                @Index("type"),
                @Index("status"),
                @Index("isFavorite"),
                @Index("totalDistanceM")
        }
)
public class JourneyEntity {

    @PrimaryKey
    @NonNull
    public String id;

    @NonNull
    public String name;

    public String description = "";

    @NonNull
    public JourneyType type = JourneyType.MOTORCYCLE;

    @NonNull
    public JourneyStatus status = JourneyStatus.RECORDING;

    public long startTimeMs;
    public long endTimeMs;
    public long totalDurationMs;
    public long movingDurationMs;
    public long pausedDurationMs;
    public long stopDurationMs;

    public double totalDistanceM;
    public double avgSpeedMs;
    public double movingAvgSpeedMs;
    public double maxSpeedMs;

    public boolean hasAltitude;
    public double minAltitudeM;
    public double maxAltitudeM;
    public double totalAscentM;
    public double totalDescentM;

    public boolean hasStartCoords;
    public double startLat;
    public double startLng;
    public boolean hasEndCoords;
    public double endLat;
    public double endLng;

    public boolean hasBoundingBox;
    public double bboxMinLat;
    public double bboxMaxLat;
    public double bboxMinLng;
    public double bboxMaxLng;

    public int pointCount;
    public int acceptedPointCount;
    public boolean isFavorite;
    public long createdAtMs;
    public long updatedAtMs;

    public JourneyEntity(@NonNull String id, @NonNull String name) {
        this.id = id;
        this.name = name;
        long now = System.currentTimeMillis();
        this.startTimeMs = now;
        this.createdAtMs = now;
        this.updatedAtMs = now;
    }
}
