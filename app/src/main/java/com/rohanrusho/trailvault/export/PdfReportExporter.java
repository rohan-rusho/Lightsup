package com.rohanrusho.trailvault.export;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;

import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.util.DateUtils;
import com.rohanrusho.trailvault.util.UnitFormatter;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * Generates an offline PDF journey report with summary telemetry and rendered route preview.
 */
public final class PdfReportExporter {

    private PdfReportExporter() {}

    public static void writePdf(OutputStream out, JourneyEntity journey,
                                List<LocationPointEntity> points, UnitSystem units) throws IOException {
        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4
        PdfDocument.Page page = doc.startPage(info);
        Canvas c = page.getCanvas();

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Header banner
        paint.setColor(Color.parseColor("#101713"));
        c.drawRect(0, 0, 595, 118, paint);

        paint.setColor(Color.parseColor("#B8D98A"));
        paint.setTextSize(12f);
        paint.setFakeBoldText(true);
        c.drawText("TRAILVAULT · OFFLINE JOURNEY REPORT", 36, 40, paint);

        paint.setColor(Color.WHITE);
        paint.setTextSize(22f);
        c.drawText(journey.name, 36, 72, paint);

        paint.setColor(Color.parseColor("#A3B5A8"));
        paint.setTextSize(11f);
        paint.setFakeBoldText(false);
        c.drawText(journey.type.getDisplayName() + "  ·  " + DateUtils.formatDateTime(journey.startTimeMs), 36, 95, paint);

        // Route visualization card
        RectF mapRect = new RectF(36, 140, 559, 430);
        paint.setColor(Color.parseColor("#141E18"));
        c.drawRoundRect(mapRect, 16, 16, paint);
        drawRoute(c, mapRect, points);

        // Metrics grid
        float y = 468f;
        drawMetricCell(c, 36, y, "DISTANCE", UnitFormatter.formatDistance(journey.totalDistanceM, units));
        drawMetricCell(c, 214, y, "TOTAL DURATION", UnitFormatter.formatDuration(journey.totalDurationMs));
        drawMetricCell(c, 392, y, "MOVING TIME", UnitFormatter.formatDuration(journey.movingDurationMs));

        y += 74f;
        drawMetricCell(c, 36, y, "AVG SPEED", UnitFormatter.formatSpeed(journey.avgSpeedMs, units));
        drawMetricCell(c, 214, y, "MAX SPEED", UnitFormatter.formatSpeed(journey.maxSpeedMs, units));
        drawMetricCell(c, 392, y, "GPS POINTS", String.valueOf(journey.acceptedPointCount));

        y += 74f;
        drawMetricCell(c, 36, y, "TOTAL ASCENT", UnitFormatter.formatAltitude(journey.totalAscentM, units));
        drawMetricCell(c, 214, y, "TOTAL DESCENT", UnitFormatter.formatAltitude(journey.totalDescentM, units));
        drawMetricCell(c, 392, y, "MAX ALTITUDE", journey.hasAltitude ? UnitFormatter.formatAltitude(journey.maxAltitudeM, units) : "—");

        // Coordinates block
        y += 86f;
        paint.setColor(Color.parseColor("#246B50"));
        paint.setTextSize(10f);
        paint.setFakeBoldText(true);
        c.drawText("START COORDINATES", 36, y, paint);
        c.drawText("FINISH COORDINATES", 300, y, paint);
        paint.setColor(Color.parseColor("#132018"));
        paint.setTextSize(12f);
        paint.setFakeBoldText(false);
        c.drawText(journey.hasStartCoords ? UnitFormatter.formatCoords(journey.startLat, journey.startLng) : "—", 36, y + 18, paint);
        c.drawText(journey.hasEndCoords ? UnitFormatter.formatCoords(journey.endLat, journey.endLng) : "—", 300, y + 18, paint);

        if (journey.description != null && !journey.description.isEmpty()) {
            y += 48f;
            paint.setColor(Color.parseColor("#55665B"));
            paint.setTextSize(11f);
            c.drawText("Notes: " + journey.description, 36, y, paint);
        }

        // Footer
        paint.setColor(Color.parseColor("#7B8C80"));
        paint.setTextSize(9.5f);
        c.drawText("Generated locally on device by TrailVault · Your journeys. Your data. Your device.", 36, 814, paint);

        doc.finishPage(page);
        doc.writeTo(out);
        doc.close();
    }

    private static void drawMetricCell(Canvas c, float x, float y, String label, String value) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.parseColor("#F1F5F0"));
        c.drawRoundRect(new RectF(x, y, x + 166, y + 60), 10, 10, p);
        p.setColor(Color.parseColor("#55665B"));
        p.setTextSize(9f);
        p.setFakeBoldText(true);
        c.drawText(label, x + 14, y + 20, p);
        p.setColor(Color.parseColor("#132018"));
        p.setTextSize(16f);
        c.drawText(value, x + 14, y + 44, p);
    }

    private static void drawRoute(Canvas c, RectF rect, List<LocationPointEntity> points) {
        Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
        grid.setColor(Color.parseColor("#223228"));
        grid.setStrokeWidth(1f);
        for (float gx = rect.left + 40; gx < rect.right; gx += 48) {
            c.drawLine(gx, rect.top, gx, rect.bottom, grid);
        }
        for (float gy = rect.top + 40; gy < rect.bottom; gy += 48) {
            c.drawLine(rect.left, gy, rect.right, gy, grid);
        }

        if (points == null || points.size() < 2) {
            Paint msg = new Paint(Paint.ANTI_ALIAS_FLAG);
            msg.setColor(Color.parseColor("#AEC0B3"));
            msg.setTextSize(12f);
            msg.setTextAlign(Paint.Align.CENTER);
            c.drawText("Insufficient GPS points for route plot", rect.centerX(), rect.centerY(), msg);
            return;
        }

        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        double minLng = Double.MAX_VALUE, maxLng = -Double.MAX_VALUE;
        for (LocationPointEntity pt : points) {
            if (!pt.isAccepted) continue;
            if (pt.latitude < minLat) minLat = pt.latitude;
            if (pt.latitude > maxLat) maxLat = pt.latitude;
            if (pt.longitude < minLng) minLng = pt.longitude;
            if (pt.longitude > maxLng) maxLng = pt.longitude;
        }
        double latSpan = Math.max(1e-5, maxLat - minLat);
        double lngSpan = Math.max(1e-5, maxLng - minLng);
        float pad = 28f;
        float w = rect.width() - pad * 2;
        float h = rect.height() - pad * 2;

        Path path = new Path();
        boolean first = true;
        float startX = 0, startY = 0, endX = 0, endY = 0;
        for (LocationPointEntity pt : points) {
            if (!pt.isAccepted) continue;
            float px = rect.left + pad + (float) ((pt.longitude - minLng) / lngSpan) * w;
            float py = rect.bottom - pad - (float) ((pt.latitude - minLat) / latSpan) * h;
            if (first) {
                path.moveTo(px, py);
                startX = px;
                startY = py;
                first = false;
            } else {
                path.lineTo(px, py);
            }
            endX = px;
            endY = py;
        }

        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(3.5f);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        line.setColor(Color.parseColor("#B8D98A"));
        c.drawPath(path, line);

        Paint marker = new Paint(Paint.ANTI_ALIAS_FLAG);
        marker.setColor(Color.parseColor("#4ADE80"));
        c.drawCircle(startX, startY, 6f, marker);
        marker.setColor(Color.parseColor("#FB923C"));
        c.drawCircle(endX, endY, 6f, marker);
    }
}
