package com.rohanrusho.trailvault.backup;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.db.entity.AppSettingsEntity;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.export.JsonExporter;
import com.rohanrusho.trailvault.util.HashUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Exports all local TrailVault data into a validated ZIP archive containing:
 * manifest.json, journeys.json, points.json, stops.json, bookmarks.json, notes.json, settings.json.
 */
public final class BackupManager {

    public static final String ENTRY_MANIFEST = "manifest.json";
    public static final String ENTRY_JOURNEYS = "journeys.json";
    public static final String ENTRY_POINTS = "points.json";
    public static final String ENTRY_STOPS = "stops.json";
    public static final String ENTRY_BOOKMARKS = "bookmarks.json";
    public static final String ENTRY_NOTES = "notes.json";
    public static final String ENTRY_SETTINGS = "settings.json";

    public static class BackupResult {
        public final int journeys;
        public final int points;
        public final int stops;
        public final int bookmarks;
        public final int notes;

        public BackupResult(int journeys, int points, int stops, int bookmarks, int notes) {
            this.journeys = journeys;
            this.points = points;
            this.stops = stops;
            this.bookmarks = bookmarks;
            this.notes = notes;
        }
    }

    private BackupManager() {}

    public static BackupResult createBackup(TrailVaultDatabase db, OutputStream out) throws Exception {
        List<JourneyEntity> journeys = db.journeyDao().getAllSync();
        List<LocationPointEntity> points = db.locationPointDao().getAllPointsSync();
        List<StopEntity> stops = db.stopDao().getAllSync();
        List<BookmarkEntity> bookmarks = db.bookmarkDao().getAllSync();
        List<JourneyNoteEntity> notes = db.journeyNoteDao().getAllSync();
        AppSettingsEntity settings = db.appSettingsDao().getSettingsSync();
        if (settings == null) settings = new AppSettingsEntity();

        JSONArray jArr = new JSONArray();
        for (JourneyEntity j : journeys) jArr.put(JsonExporter.journeyToJson(j));
        byte[] jBytes = jArr.toString().getBytes(StandardCharsets.UTF_8);

        JSONArray pArr = new JSONArray();
        for (LocationPointEntity p : points) pArr.put(JsonExporter.pointToJson(p));
        byte[] pBytes = pArr.toString().getBytes(StandardCharsets.UTF_8);

        JSONArray sArr = new JSONArray();
        for (StopEntity s : stops) sArr.put(JsonExporter.stopToJson(s));
        byte[] sBytes = sArr.toString().getBytes(StandardCharsets.UTF_8);

        JSONArray bArr = new JSONArray();
        for (BookmarkEntity b : bookmarks) bArr.put(JsonExporter.bookmarkToJson(b));
        byte[] bBytes = bArr.toString().getBytes(StandardCharsets.UTF_8);

        JSONArray nArr = new JSONArray();
        for (JourneyNoteEntity n : notes) nArr.put(JsonExporter.noteToJson(n));
        byte[] nBytes = nArr.toString().getBytes(StandardCharsets.UTF_8);

        JSONObject setObj = new JSONObject();
        setObj.put("themeMode", settings.themeMode.name());
        setObj.put("unitSystem", settings.unitSystem.name());
        setObj.put("trackingMode", settings.trackingMode.name());
        setObj.put("defaultJourneyType", settings.defaultJourneyType.name());
        setObj.put("gpsIntervalMs", settings.gpsIntervalMs);
        setObj.put("minDistanceM", settings.minDistanceM);
        setObj.put("accuracyThresholdM", settings.accuracyThresholdM);
        setObj.put("maxSpeedSpikeMs", settings.maxSpeedSpikeMs);
        setObj.put("elevationSmoothingAlpha", settings.elevationSmoothingAlpha);
        setObj.put("elevationHysteresisM", settings.elevationHysteresisM);
        setObj.put("autoStopEnabled", settings.autoStopEnabled);
        setObj.put("autoStopRadiusM", settings.autoStopRadiusM);
        setObj.put("autoStopDurationSec", settings.autoStopDurationSec);
        setObj.put("showNotificationStats", settings.showNotificationStats);
        setObj.put("userDisplayName", settings.userDisplayName == null ? "Explorer" : settings.userDisplayName);
        byte[] setBytes = setObj.toString().getBytes(StandardCharsets.UTF_8);

        JSONObject checksums = new JSONObject();
        checksums.put(ENTRY_JOURNEYS, HashUtils.sha256(jBytes));
        checksums.put(ENTRY_POINTS, HashUtils.sha256(pBytes));
        checksums.put(ENTRY_STOPS, HashUtils.sha256(sBytes));
        checksums.put(ENTRY_BOOKMARKS, HashUtils.sha256(bBytes));
        checksums.put(ENTRY_NOTES, HashUtils.sha256(nBytes));
        checksums.put(ENTRY_SETTINGS, HashUtils.sha256(setBytes));

        JSONObject manifest = new JSONObject();
        manifest.put("app", "TrailVault");
        manifest.put("formatVersion", 1);
        manifest.put("schemaVersion", TrailVaultDatabase.SCHEMA_VERSION);
        manifest.put("createdAtMs", System.currentTimeMillis());
        manifest.put("counts", new JSONObject()
                .put("journeys", journeys.size())
                .put("points", points.size())
                .put("stops", stops.size())
                .put("bookmarks", bookmarks.size())
                .put("notes", notes.size()));
        manifest.put("checksums", checksums);
        byte[] mBytes = manifest.toString(2).getBytes(StandardCharsets.UTF_8);

        try (ZipOutputStream zos = new ZipOutputStream(out)) {
            writeEntry(zos, ENTRY_MANIFEST, mBytes);
            writeEntry(zos, ENTRY_JOURNEYS, jBytes);
            writeEntry(zos, ENTRY_POINTS, pBytes);
            writeEntry(zos, ENTRY_STOPS, sBytes);
            writeEntry(zos, ENTRY_BOOKMARKS, bBytes);
            writeEntry(zos, ENTRY_NOTES, nBytes);
            writeEntry(zos, ENTRY_SETTINGS, setBytes);
            zos.finish();
        }

        return new BackupResult(journeys.size(), points.size(), stops.size(), bookmarks.size(), notes.size());
    }

    private static void writeEntry(ZipOutputStream zos, String name, byte[] data) throws Exception {
        ZipEntry entry = new ZipEntry(name);
        zos.putNextEntry(entry);
        zos.write(data);
        zos.closeEntry();
    }
}
