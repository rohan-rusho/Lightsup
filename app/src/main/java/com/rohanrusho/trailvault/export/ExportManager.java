package com.rohanrusho.trailvault.export;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.core.content.FileProvider;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.util.StorageUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Coordinates exporting a journey to GPX, KML, CSV, JSON, or PDF via SAF or FileProvider share sheet.
 */
public class ExportManager {

    public enum Format {
        GPX("gpx", "application/gpx+xml"),
        KML("kml", "application/vnd.google-earth.kml+xml"),
        CSV("csv", "text/csv"),
        JSON("json", "application/json"),
        PDF("pdf", "application/pdf");

        public final String ext;
        public final String mimeType;

        Format(String ext, String mimeType) {
            this.ext = ext;
            this.mimeType = mimeType;
        }
    }

    private final Context context;
    private final TrailVaultDatabase db;

    public ExportManager(Context context, TrailVaultDatabase db) {
        this.context = context.getApplicationContext();
        this.db = db;
    }

    public String suggestedFilename(JourneyEntity j, Format fmt) {
        return StorageUtils.sanitizeFilename(j.name) + "." + fmt.ext;
    }

    public void exportToStream(String journeyId, Format format, UnitSystem units, OutputStream out) throws Exception {
        JourneyEntity j = db.journeyDao().getByIdSync(journeyId);
        if (j == null) throw new IllegalStateException("Journey not found");

        List<LocationPointEntity> allPts = db.locationPointDao().getAllForJourneySync(journeyId);
        List<StopEntity> stops = db.stopDao().getForJourneySync(journeyId);
        List<BookmarkEntity> bms = db.bookmarkDao().getForJourneySync(journeyId);
        List<JourneyNoteEntity> notes = db.journeyNoteDao().getForJourneySync(journeyId);

        switch (format) {
            case GPX:
                out.write(GpxExporter.export(j, allPts, stops, bms).getBytes(StandardCharsets.UTF_8));
                break;
            case KML:
                out.write(KmlExporter.export(j, allPts, stops, bms).getBytes(StandardCharsets.UTF_8));
                break;
            case CSV:
                out.write(CsvExporter.export(allPts).getBytes(StandardCharsets.UTF_8));
                break;
            case JSON:
                out.write(JsonExporter.export(j, allPts, stops, bms, notes).getBytes(StandardCharsets.UTF_8));
                break;
            case PDF:
                PdfReportExporter.writePdf(out, j, allPts, units);
                break;
        }
        out.flush();
    }

    public File exportToShareCache(String journeyId, Format format, UnitSystem units) throws Exception {
        JourneyEntity j = db.journeyDao().getByIdSync(journeyId);
        if (j == null) throw new IllegalStateException("Journey not found");
        File dir = new File(context.getCacheDir(), "exports");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Unable to create export directory");
        }
        File target = new File(dir, suggestedFilename(j, format));
        try (FileOutputStream fos = new FileOutputStream(target)) {
            exportToStream(journeyId, format, units, fos);
        }
        return target;
    }

    public Intent buildShareIntent(File file, Format format) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(format.mimeType);
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return Intent.createChooser(intent, "Share " + format.name() + " export");
    }
}
