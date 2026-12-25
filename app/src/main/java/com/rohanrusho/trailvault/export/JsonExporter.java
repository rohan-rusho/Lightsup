package com.rohanrusho.trailvault.export;

import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;

/**
 * Generates structured JSON export of a journey and all related entities.
 */
public final class JsonExporter {

    private JsonExporter() {}

    public static String export(JourneyEntity journey,
                                List<LocationPointEntity> points,
                                List<StopEntity> stops,
                                List<BookmarkEntity> bookmarks,
                                List<JourneyNoteEntity> notes) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("format", "trailvault_journey_v1");
        root.put("journey", journeyToJson(journey));

        JSONArray ptsArr = new JSONArray();
        if (points != null) {
            for (LocationPointEntity p : points) ptsArr.put(pointToJson(p));
        }
        root.put("points", ptsArr);

        JSONArray stopsArr = new JSONArray();
        if (stops != null) {
            for (StopEntity s : stops) stopsArr.put(stopToJson(s));
        }
        root.put("stops", stopsArr);

        JSONArray bmArr = new JSONArray();
        if (bookmarks != null) {
            for (BookmarkEntity b : bookmarks) bmArr.put(bookmarkToJson(b));
        }
        root.put("bookmarks", bmArr);

        JSONArray notesArr = new JSONArray();
        if (notes != null) {
            for (JourneyNoteEntity n : notes) notesArr.put(noteToJson(n));
        }
        root.put("notes", notesArr);
        return root.toString(2);
    }

    public static JSONObject journeyToJson(JourneyEntity j) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", j.id);
        o.put("name", j.name);
        o.put("description", j.description == null ? "" : j.description);
        o.put("type", j.type.name());
        o.put("status", j.status.name());
        o.put("startTimeMs", j.startTimeMs);
        o.put("endTimeMs", j.endTimeMs);
        o.put("totalDurationMs", j.totalDurationMs);
        o.put("movingDurationMs", j.movingDurationMs);
        o.put("pausedDurationMs", j.pausedDurationMs);
        o.put("stopDurationMs", j.stopDurationMs);
        o.put("totalDistanceM", j.totalDistanceM);
        o.put("avgSpeedMs", j.avgSpeedMs);
        o.put("movingAvgSpeedMs", j.movingAvgSpeedMs);
        o.put("maxSpeedMs", j.maxSpeedMs);
        o.put("hasAltitude", j.hasAltitude);
        o.put("minAltitudeM", j.minAltitudeM);
        o.put("maxAltitudeM", j.maxAltitudeM);
        o.put("totalAscentM", j.totalAscentM);
        o.put("totalDescentM", j.totalDescentM);
        o.put("hasStartCoords", j.hasStartCoords);
        o.put("startLat", j.startLat);
        o.put("startLng", j.startLng);
        o.put("hasEndCoords", j.hasEndCoords);
        o.put("endLat", j.endLat);
        o.put("endLng", j.endLng);
        o.put("hasBoundingBox", j.hasBoundingBox);
        o.put("bboxMinLat", j.bboxMinLat);
        o.put("bboxMaxLat", j.bboxMaxLat);
        o.put("bboxMinLng", j.bboxMinLng);
        o.put("bboxMaxLng", j.bboxMaxLng);
        o.put("pointCount", j.pointCount);
        o.put("acceptedPointCount", j.acceptedPointCount);
        o.put("isFavorite", j.isFavorite);
        o.put("createdAtMs", j.createdAtMs);
        o.put("updatedAtMs", j.updatedAtMs);
        return o;
    }

    public static JSONObject pointToJson(LocationPointEntity p) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("journeyId", p.journeyId);
        o.put("sequence", p.sequence);
        o.put("lat", p.latitude);
        o.put("lng", p.longitude);
        o.put("hasAltitude", p.hasAltitude);
        o.put("altitudeM", p.altitudeM);
        o.put("smoothedAltitudeM", p.smoothedAltitudeM);
        o.put("accuracyM", p.horizontalAccuracyM);
        o.put("hasVerticalAccuracy", p.hasVerticalAccuracy);
        o.put("verticalAccuracyM", p.verticalAccuracyM);
        o.put("hasSpeed", p.hasSpeed);
        o.put("speedMs", p.speedMs);
        o.put("hasBearing", p.hasBearing);
        o.put("bearingDeg", p.bearingDeg);
        o.put("timestampMs", p.timestampMs);
        o.put("elapsedMs", p.elapsedMs);
        o.put("isAccepted", p.isAccepted);
        o.put("rejectReason", p.rejectReason == null ? "" : p.rejectReason);
        o.put("provider", p.provider == null ? "gps" : p.provider);
        o.put("isRawStationary", p.isRawStationary);
        return o;
    }

    public static JSONObject stopToJson(StopEntity s) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", s.id);
        o.put("journeyId", s.journeyId);
        o.put("name", s.name);
        o.put("note", s.note == null ? "" : s.note);
        o.put("lat", s.latitude);
        o.put("lng", s.longitude);
        o.put("arrivalTimeMs", s.arrivalTimeMs);
        o.put("departureTimeMs", s.departureTimeMs);
        o.put("durationMs", s.durationMs);
        o.put("isAutoDetected", s.isAutoDetected);
        return o;
    }

    public static JSONObject bookmarkToJson(BookmarkEntity b) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", b.id);
        o.put("journeyId", b.journeyId);
        o.put("title", b.title);
        o.put("category", b.category.name());
        o.put("note", b.note == null ? "" : b.note);
        o.put("lat", b.latitude);
        o.put("lng", b.longitude);
        o.put("hasAltitude", b.hasAltitude);
        o.put("altitudeM", b.altitudeM);
        o.put("timestampMs", b.timestampMs);
        return o;
    }

    public static JSONObject noteToJson(JourneyNoteEntity n) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", n.id);
        o.put("journeyId", n.journeyId);
        o.put("title", n.title);
        o.put("content", n.content);
        o.put("createdAtMs", n.createdAtMs);
        o.put("updatedAtMs", n.updatedAtMs);
        return o;
    }
}
