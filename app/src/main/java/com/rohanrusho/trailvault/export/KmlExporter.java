package com.rohanrusho.trailvault.export;

import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;

import java.util.List;
import java.util.Locale;

/**
 * Generates KML 2.2 files with route LineString, start/end pins, bookmarks, and stop markers.
 */
public final class KmlExporter {

    private KmlExporter() {}

    public static String export(JourneyEntity journey,
                                List<LocationPointEntity> points,
                                List<StopEntity> stops,
                                List<BookmarkEntity> bookmarks) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n");
        sb.append("  <Document>\n");
        sb.append("    <name>").append(GpxExporter.xmlEscape(journey.name)).append("</name>\n");
        if (journey.description != null && !journey.description.isEmpty()) {
            sb.append("    <description>").append(GpxExporter.xmlEscape(journey.description)).append("</description>\n");
        }
        sb.append("    <Style id=\"routeStyle\"><LineStyle><color>ff8ad9b8</color><width>4</width></LineStyle></Style>\n");

        // Route LineString
        sb.append("    <Placemark>\n");
        sb.append("      <name>").append(GpxExporter.xmlEscape(journey.name)).append(" Route</name>\n");
        sb.append("      <styleUrl>#routeStyle</styleUrl>\n");
        sb.append("      <LineString><tessellate>1</tessellate><coordinates>\n");
        if (points != null) {
            for (LocationPointEntity p : points) {
                if (!p.isAccepted) continue;
                double alt = p.hasAltitude ? p.smoothedAltitudeM : 0.0;
                sb.append(String.format(Locale.US, "        %.7f,%.7f,%.2f\n", p.longitude, p.latitude, alt));
            }
        }
        sb.append("      </coordinates></LineString>\n");
        sb.append("    </Placemark>\n");

        if (journey.hasStartCoords) {
            appendPoint(sb, "Start", "Journey start", journey.startLat, journey.startLng, 0.0);
        }
        if (journey.hasEndCoords) {
            appendPoint(sb, "Finish", "Journey finish", journey.endLat, journey.endLng, 0.0);
        }
        if (bookmarks != null) {
            for (BookmarkEntity bm : bookmarks) {
                appendPoint(sb, bm.title, bm.category.getDisplayName() + (bm.note.isEmpty() ? "" : ": " + bm.note),
                        bm.latitude, bm.longitude, bm.hasAltitude ? bm.altitudeM : 0.0);
            }
        }
        if (stops != null) {
            for (StopEntity stop : stops) {
                appendPoint(sb, stop.name, stop.note, stop.latitude, stop.longitude, 0.0);
            }
        }

        sb.append("  </Document>\n");
        sb.append("</kml>\n");
        return sb.toString();
    }

    private static void appendPoint(StringBuilder sb, String name, String desc, double lat, double lng, double alt) {
        sb.append("    <Placemark>\n");
        sb.append("      <name>").append(GpxExporter.xmlEscape(name)).append("</name>\n");
        if (desc != null && !desc.isEmpty()) {
            sb.append("      <description>").append(GpxExporter.xmlEscape(desc)).append("</description>\n");
        }
        sb.append(String.format(Locale.US, "      <Point><coordinates>%.7f,%.7f,%.2f</coordinates></Point>\n", lng, lat, alt));
        sb.append("    </Placemark>\n");
    }
}
