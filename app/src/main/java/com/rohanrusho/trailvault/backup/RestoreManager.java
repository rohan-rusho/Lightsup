package com.rohanrusho.trailvault.backup;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.data.model.BookmarkCategory;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.ThemeMode;
import com.rohanrusho.trailvault.data.model.TrackingMode;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.util.HashUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Validates and transactionally restores a TrailVault ZIP backup.
 * Verifies manifest, schema compatibility, SHA-256 checksums, and skips duplicate journey IDs
 * so existing user data is never accidentally overwritten.
 */
public final class RestoreManager {

    public static class RestoreResult {
        public final int journeysImported;
        public final int journeysSkipped;
        public final int pointsImported;
        public final int stopsImported;
        public final int bookmarksImported;
        public final int notesImported;
        public final boolean settingsRestored;

        public RestoreResult(int journeysImported, int journeysSkipped, int pointsImported,
                             int stopsImported, int bookmarksImported, int notesImported, boolean settingsRestored) {
            this.journeysImported = journeysImported;
            this.journeysSkipped = journeysSkipped;
            this.pointsImported = pointsImported;
            this.stopsImported = stopsImported;
            this.bookmarksImported = bookmarksImported;
            this.notesImported = notesImported;
            this.settingsRestored = settingsRestored;
        }
    }

    private RestoreManager() {}

    public static RestoreResult restoreBackup(TrailVaultDatabase db, InputStream in, boolean restoreSettings) throws Exception {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream zis = new ZipInputStream(in)) {
            ZipEntry entry;
            byte[] buf = new byte[8192];
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                String name = entry.getName();
                // Protect against zip-slip paths
                if (name.contains("..") || name.startsWith("/")) {
                    throw new IllegalArgumentException("Invalid archive entry path: " + name);
                }
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                int read;
                while ((read = zis.read(buf)) != -1) {
                    baos.write(buf, 0, read);
                }
                entries.put(name, baos.toByteArray());
                zis.closeEntry();
            }
        }

        if (!entries.containsKey(BackupManager.ENTRY_MANIFEST) || !entries.containsKey(BackupManager.ENTRY_JOURNEYS)) {
            throw new IllegalArgumentException("Not a valid TrailVault backup archive (missing manifest or journeys).");
        }

        JSONObject manifest = new JSONObject(new String(entries.get(BackupManager.ENTRY_MANIFEST), StandardCharsets.UTF_8));
        if (!"TrailVault".equals(manifest.optString("app"))) {
            throw new IllegalArgumentException("Backup archive does not belong to TrailVault.");
        }
        int schemaVersion = manifest.optInt("schemaVersion", -1);
        if (schemaVersion <= 0 || schemaVersion > TrailVaultDatabase.SCHEMA_VERSION) {
            throw new IllegalArgumentException("Incompatible backup schema version: " + schemaVersion);
        }

        // Verify SHA-256 checksums if present
        JSONObject checksums = manifest.optJSONObject("checksums");
        if (checksums != null) {
            verifyChecksum(checksums, entries, BackupManager.ENTRY_JOURNEYS);
            verifyChecksum(checksums, entries, BackupManager.ENTRY_POINTS);
            verifyChecksum(checksums, entries, BackupManager.ENTRY_STOPS);
            verifyChecksum(checksums, entries, BackupManager.ENTRY_BOOKMARKS);
            verifyChecksum(checksums, entries, BackupManager.ENTRY_NOTES);
            verifyChecksum(checksums, entries, BackupManager.ENTRY_SETTINGS);
        }

        JSONArray jArr = new JSONArray(new String(entries.get(BackupManager.ENTRY_JOURNEYS), StandardCharsets.UTF_8));
        JSONArray pArr = readArray(entries, BackupManager.ENTRY_POINTS);
        JSONArray sArr = readArray(entries, BackupManager.ENTRY_STOPS);
        JSONArray bArr = readArray(entries, BackupManager.ENTRY_BOOKMARKS);
        JSONArray nArr = readArray(entries, BackupManager.ENTRY_NOTES);

        final int[] imported = {0, 0, 0, 0, 0, 0}; // jImp, jSkip, p, s, b, n
        final boolean[] settingsApplied = {false};

        db.runInTransaction(() -> {
            Set<String> acceptedJourneyIds = new HashSet<>();
            try {
                for (int i = 0; i < jArr.length(); i++) {
                    JSONObject o = jArr.getJSONObject(i);
                    String id = o.getString("id");
                    if (db.journeyDao().countByIdSync(id) > 0) {
                        imported[1]++;
                        continue;
                    }
                    JourneyEntity j = parseJourney(o);
                    db.journeyDao().insert(j);
                    acceptedJourneyIds.add(id);
                    imported[0]++;
                }

                List<LocationPointEntity> ptsBatch = new ArrayList<>();
                for (int i = 0; i < pArr.length(); i++) {
                    JSONObject o = pArr.getJSONObject(i);
                    String jId = o.getString("journeyId");
                    if (!acceptedJourneyIds.contains(jId)) continue;
                    ptsBatch.add(parsePoint(o));
                    imported[2]++;
                }
                if (!ptsBatch.isEmpty()) db.locationPointDao().insertAll(ptsBatch);

                List<StopEntity> stopsBatch = new ArrayList<>();
                for (int i = 0; i < sArr.length(); i++) {
                    JSONObject o = sArr.getJSONObject(i);
                    if (!acceptedJourneyIds.contains(o.getString("journeyId"))) continue;
                    stopsBatch.add(parseStop(o));
                    imported[3]++;
                }
                if (!stopsBatch.isEmpty()) db.stopDao().insertAll(stopsBatch);

                List<BookmarkEntity> bmBatch = new ArrayList<>();
                for (int i = 0; i < bArr.length(); i++) {
                    JSONObject o = bArr.getJSONObject(i);
                    if (!acceptedJourneyIds.contains(o.getString("journeyId"))) continue;
                    bmBatch.add(parseBookmark(o));
                    imported[4]++;
                }
                if (!bmBatch.isEmpty()) db.bookmarkDao().insertAll(bmBatch);

                List<JourneyNoteEntity> noteBatch = new ArrayList<>();
                for (int i = 0; i < nArr.length(); i++) {
                    JSONObject o = nArr.getJSONObject(i);
                    if (!acceptedJourneyIds.contains(o.getString("journeyId"))) continue;
                    noteBatch.add(parseNote(o));
                    imported[5]++;
                }
                if (!noteBatch.isEmpty()) db.journeyNoteDao().insertAll(noteBatch);

                if (restoreSettings && entries.containsKey(BackupManager.ENTRY_SETTINGS)) {
                    JSONObject so = new JSONObject(new String(entries.get(BackupManager.ENTRY_SETTINGS), StandardCharsets.UTF_8));
                    AppSettingsEntity s = new AppSettingsEntity();
                    s.id = 1;
                    s.themeMode = ThemeMode.valueOf(so.optString("themeMode", ThemeMode.DARK.name()));
                    s.unitSystem = UnitSystem.valueOf(so.optString("unitSystem", UnitSystem.METRIC.name()));
                    s.trackingMode = TrackingMode.valueOf(so.optString("trackingMode", TrackingMode.HIGH_ACCURACY.name()));
                    s.defaultJourneyType = JourneyType.fromName(so.optString("defaultJourneyType", JourneyType.MOTORCYCLE.name()));
                    s.gpsIntervalMs = so.optLong("gpsIntervalMs", 2000L);
                    s.minDistanceM = (float) so.optDouble("minDistanceM", 3.0);
                    s.accuracyThresholdM = (float) so.optDouble("accuracyThresholdM", 25.0);
                    s.maxSpeedSpikeMs = (float) so.optDouble("maxSpeedSpikeMs", 85.0);
                    s.elevationSmoothingAlpha = (float) so.optDouble("elevationSmoothingAlpha", 0.25);
                    s.elevationHysteresisM = (float) so.optDouble("elevationHysteresisM", 2.5);
                    s.autoStopEnabled = so.optBoolean("autoStopEnabled", true);
                    s.autoStopRadiusM = (float) so.optDouble("autoStopRadiusM", 18.0);
                    s.autoStopDurationSec = so.optInt("autoStopDurationSec", 120);
                    s.showNotificationStats = so.optBoolean("showNotificationStats", true);
                    s.userDisplayName = so.optString("userDisplayName", "Explorer");
                    s.updatedAtMs = System.currentTimeMillis();
                    db.appSettingsDao().upsert(s);
                    settingsApplied[0] = true;
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed restoring backup payload: " + e.getMessage(), e);
            }
        });

        return new RestoreResult(imported[0], imported[1], imported[2], imported[3], imported[4], imported[5], settingsApplied[0]);
    }

    private static void verifyChecksum(JSONObject checksums, Map<String, byte[]> entries, String name) {
        if (!checksums.has(name) || !entries.containsKey(name)) return;
        String expected = checksums.optString(name, "");
        String actual = HashUtils.sha256(entries.get(name));
        if (!expected.isEmpty() && !expected.equalsIgnoreCase(actual)) {
            throw new IllegalArgumentException("Checksum mismatch for " + name + " (corrupted backup file).");
        }
    }

    private static JSONArray readArray(Map<String, byte[]> entries, String name) throws Exception {
        if (!entries.containsKey(name)) return new JSONArray();
        return new JSONArray(new String(entries.get(name), StandardCharsets.UTF_8));
    }

    private static JourneyEntity parseJourney(JSONObject o) throws Exception {
        JourneyEntity j = new JourneyEntity(o.getString("id"), o.getString("name"));
        j.description = o.optString("description", "");
        j.type = JourneyType.fromName(o.optString("type", "OTHER"));
        try {
            j.status = JourneyStatus.valueOf(o.optString("status", "COMPLETED"));
        } catch (IllegalArgumentException e) {
            j.status = JourneyStatus.COMPLETED;
        }
        j.startTimeMs = o.optLong("startTimeMs", System.currentTimeMillis());
        j.endTimeMs = o.optLong("endTimeMs", 0L);
        j.totalDurationMs = o.optLong("totalDurationMs", 0L);
        j.movingDurationMs = o.optLong("movingDurationMs", 0L);
        j.pausedDurationMs = o.optLong("pausedDurationMs", 0L);
        j.stopDurationMs = o.optLong("stopDurationMs", 0L);
        j.totalDistanceM = o.optDouble("totalDistanceM", 0.0);
        j.avgSpeedMs = o.optDouble("avgSpeedMs", 0.0);
        j.movingAvgSpeedMs = o.optDouble("movingAvgSpeedMs", 0.0);
        j.maxSpeedMs = o.optDouble("maxSpeedMs", 0.0);
        j.hasAltitude = o.optBoolean("hasAltitude", false);
        j.minAltitudeM = o.optDouble("minAltitudeM", 0.0);
        j.maxAltitudeM = o.optDouble("maxAltitudeM", 0.0);
        j.totalAscentM = o.optDouble("totalAscentM", 0.0);
        j.totalDescentM = o.optDouble("totalDescentM", 0.0);
        j.hasStartCoords = o.optBoolean("hasStartCoords", false);
        j.startLat = o.optDouble("startLat", 0.0);
        j.startLng = o.optDouble("startLng", 0.0);
        j.hasEndCoords = o.optBoolean("hasEndCoords", false);
        j.endLat = o.optDouble("endLat", 0.0);
        j.endLng = o.optDouble("endLng", 0.0);
        j.hasBoundingBox = o.optBoolean("hasBoundingBox", false);
        j.bboxMinLat = o.optDouble("bboxMinLat", 0.0);
        j.bboxMaxLat = o.optDouble("bboxMaxLat", 0.0);
        j.bboxMinLng = o.optDouble("bboxMinLng", 0.0);
        j.bboxMaxLng = o.optDouble("bboxMaxLng", 0.0);
        j.pointCount = o.optInt("pointCount", 0);
        j.acceptedPointCount = o.optInt("acceptedPointCount", 0);
        j.isFavorite = o.optBoolean("isFavorite", false);
        j.createdAtMs = o.optLong("createdAtMs", j.startTimeMs);
        j.updatedAtMs = o.optLong("updatedAtMs", j.createdAtMs);
        return j;
    }

    private static LocationPointEntity parsePoint(JSONObject o) throws Exception {
        LocationPointEntity p = new LocationPointEntity(o.getString("journeyId"));
        p.sequence = o.optInt("sequence", 0);
        p.latitude = o.getDouble("lat");
        p.longitude = o.getDouble("lng");
        p.hasAltitude = o.optBoolean("hasAltitude", false);
        p.altitudeM = o.optDouble("altitudeM", 0.0);
        p.smoothedAltitudeM = o.optDouble("smoothedAltitudeM", p.altitudeM);
        p.horizontalAccuracyM = (float) o.optDouble("accuracyM", 0.0);
        p.hasVerticalAccuracy = o.optBoolean("hasVerticalAccuracy", false);
        p.verticalAccuracyM = (float) o.optDouble("verticalAccuracyM", 0.0);
        p.hasSpeed = o.optBoolean("hasSpeed", false);
        p.speedMs = (float) o.optDouble("speedMs", 0.0);
        p.hasBearing = o.optBoolean("hasBearing", false);
        p.bearingDeg = (float) o.optDouble("bearingDeg", 0.0);
        p.timestampMs = o.optLong("timestampMs", 0L);
        p.elapsedMs = o.optLong("elapsedMs", 0L);
        p.isAccepted = o.optBoolean("isAccepted", true);
        p.rejectReason = o.optString("rejectReason", "");
        p.provider = o.optString("provider", "gps");
        p.isRawStationary = o.optBoolean("isRawStationary", false);
        return p;
    }

    private static StopEntity parseStop(JSONObject o) throws Exception {
        StopEntity s = new StopEntity(o.getString("id"), o.getString("journeyId"));
        s.name = o.optString("name", "Stop");
        s.note = o.optString("note", "");
        s.latitude = o.getDouble("lat");
        s.longitude = o.getDouble("lng");
        s.arrivalTimeMs = o.optLong("arrivalTimeMs", 0L);
        s.departureTimeMs = o.optLong("departureTimeMs", 0L);
        s.durationMs = o.optLong("durationMs", 0L);
        s.isAutoDetected = o.optBoolean("isAutoDetected", true);
        return s;
    }

    private static BookmarkEntity parseBookmark(JSONObject o) throws Exception {
        BookmarkEntity b = new BookmarkEntity(o.getString("id"), o.getString("journeyId"));
        b.title = o.optString("title", "Bookmark");
        b.category = BookmarkCategory.fromName(o.optString("category", "CUSTOM"));
        b.note = o.optString("note", "");
        b.latitude = o.getDouble("lat");
        b.longitude = o.getDouble("lng");
        b.hasAltitude = o.optBoolean("hasAltitude", false);
        b.altitudeM = o.optDouble("altitudeM", 0.0);
        b.timestampMs = o.optLong("timestampMs", 0L);
        return b;
    }

    private static JourneyNoteEntity parseNote(JSONObject o) throws Exception {
        JourneyNoteEntity n = new JourneyNoteEntity(o.getString("id"), o.getString("journeyId"));
        n.title = o.optString("title", "");
        n.content = o.optString("content", "");
        n.createdAtMs = o.optLong("createdAtMs", 0L);
        n.updatedAtMs = o.optLong("updatedAtMs", 0L);
        return n;
    }
}
