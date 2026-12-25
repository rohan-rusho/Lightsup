package com.rohanrusho.trailvault.export;

import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.util.DateUtils;

import java.util.List;
import java.util.Locale;

/**
 * Generates standard GPX 1.1 XML including track, segments, timestamps, elevation,
 * and waypoints for bookmarks and stops.
 */
public final class GpxExporter {

    private GpxExporter() {}

    public static String export(JourneyEntity journey,
                                List<LocationPointEntity> points,
                                List<StopEntity> stops,
                                List<BookmarkEntity> bookmarks) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<gpx version=\"1.1\" creator=\"TrailVault Offline Journey Recorder\" ");
        sb.append("xmlns=\"http://www.topografix.com/GPX/1/1\">\n");

        sb.append("  <metadata>\n");
        sb.append("    <name>").append(xmlEscape(journey.name)).append("</name>\n");
        if (journey.description != null && !journey.description.isEmpty()) {
            sb.append("    <desc>").append(xmlEscape(journey.description)).append("</desc>\n");
        }
        sb.append("    <time>").append(DateUtils.formatIso8601Utc(journey.startTimeMs)).append("</time>\n");
        sb.append("  </metadata>\n");

        if (bookmarks != null) {
            for (BookmarkEntity bm : bookmarks) {
                sb.append(String.format(Locale.US, "  <wpt lat=\"%.7f\" lon=\"%.7f\">\n", bm.latitude, bm.longitude));
                if (bm.hasAltitude) {
                    sb.append(String.format(Locale.US, "    <ele>%.2f</ele>\n", bm.altitudeM));
                }
                sb.append("    <time>").append(DateUtils.formatIso8601Utc(bm.timestampMs)).append("</time>\n");
                sb.append("    <name>").append(xmlEscape(bm.title)).append("</name>\n");
                if (bm.note != null && !bm.note.isEmpty()) {
                    sb.append("    <desc>").append(xmlEscape(bm.note)).append("</desc>\n");
                }
                sb.append("    <type>").append(xmlEscape(bm.category.getDisplayName())).append("</type>\n");
                sb.append("  </wpt>\n");
            }
        }

        if (stops != null) {
            for (StopEntity stop : stops) {
                sb.append(String.format(Locale.US, "  <wpt lat=\"%.7f\" lon=\"%.7f\">\n", stop.latitude, stop.longitude));
                sb.append("    <time>").append(DateUtils.formatIso8601Utc(stop.arrivalTimeMs)).append("</time>\n");
                sb.append("    <name>").append(xmlEscape(stop.name)).append("</name>\n");
                if (stop.note != null && !stop.note.isEmpty()) {
                    sb.append("    <desc>").append(xmlEscape(stop.note)).append("</desc>\n");
                }
                sb.append("    <type>Stop</type>\n");
                sb.append("  </wpt>\n");
            }
        }

        sb.append("  <trk>\n");
        sb.append("    <name>").append(xmlEscape(journey.name)).append("</name>\n");
        sb.append("    <type>").append(xmlEscape(journey.type.getDisplayName())).append("</type>\n");
        sb.append("    <trkseg>\n");

        if (points != null) {
            for (LocationPointEntity p : points) {
                if (!p.isAccepted) continue;
                sb.append(String.format(Locale.US, "      <trkpt lat=\"%.7f\" lon=\"%.7f\">\n", p.latitude, p.longitude));
                if (p.hasAltitude) {
                    sb.append(String.format(Locale.US, "        <ele>%.2f</ele>\n", p.smoothedAltitudeM));
                }
                sb.append("        <time>").append(DateUtils.formatIso8601Utc(p.timestampMs)).append("</time>\n");
                sb.append("      </trkpt>\n");
            }
        }

        sb.append("    </trkseg>\n");
        sb.append("  </trk>\n");
        sb.append("</gpx>\n");
        return sb.toString();
    }

    static String xmlEscape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
