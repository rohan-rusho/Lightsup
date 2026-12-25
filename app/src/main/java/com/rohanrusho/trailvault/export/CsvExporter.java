package com.rohanrusho.trailvault.export;

import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.util.DateUtils;

import java.util.List;
import java.util.Locale;

/**
 * Generates RFC-4180 CSV containing all recorded GPS points with accuracy & acceptance status.
 */
public final class CsvExporter {

    private CsvExporter() {}

    public static String export(List<LocationPointEntity> points) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("sequence,timestamp_ms,timestamp_utc,latitude,longitude,altitude_m,smoothed_altitude_m,speed_ms,bearing_deg,accuracy_m,accepted,reject_reason,provider\n");
        if (points != null) {
            for (LocationPointEntity p : points) {
                sb.append(String.format(Locale.US,
                        "%d,%d,%s,%.7f,%.7f,%.2f,%.2f,%.3f,%.2f,%.2f,%s,%s,%s\n",
                        p.sequence,
                        p.timestampMs,
                        DateUtils.formatIso8601Utc(p.timestampMs),
                        p.latitude,
                        p.longitude,
                        p.hasAltitude ? p.altitudeM : 0.0,
                        p.hasAltitude ? p.smoothedAltitudeM : 0.0,
                        p.speedMs,
                        p.bearingDeg,
                        p.horizontalAccuracyM,
                        p.isAccepted ? "true" : "false",
                        escapeCsv(p.rejectReason),
                        escapeCsv(p.provider)
                ));
            }
        }
        return sb.toString();
    }

    private static String escapeCsv(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
