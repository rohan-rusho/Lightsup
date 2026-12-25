package com.rohanrusho.trailvault;

import com.rohanrusho.trailvault.data.db.entity.BookmarkEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.JourneyNoteEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.data.model.BookmarkCategory;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.export.CsvExporter;
import com.rohanrusho.trailvault.export.GpxExporter;
import com.rohanrusho.trailvault.export.JsonExporter;
import com.rohanrusho.trailvault.export.KmlExporter;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ExportGeneratorsTest {

    private JourneyEntity sampleJourney() {
        JourneyEntity j = new JourneyEntity("j-123", "Morning Ride & Hills");
        j.type = JourneyType.MOTORCYCLE;
        j.status = JourneyStatus.COMPLETED;
        j.description = "Offline test route";
        j.startTimeMs = 1_700_000_000_000L;
        j.endTimeMs = 1_700_000_600_000L;
        j.hasStartCoords = true;
        j.startLat = 23.8103;
        j.startLng = 90.4125;
        j.hasEndCoords = true;
        j.endLat = 23.8203;
        j.endLng = 90.4225;
        return j;
    }

    private List<LocationPointEntity> samplePoints() {
        LocationPointEntity p1 = new LocationPointEntity("j-123");
        p1.sequence = 1; p1.latitude = 23.8103; p1.longitude = 90.4125;
        p1.hasAltitude = true; p1.altitudeM = 12; p1.smoothedAltitudeM = 12;
        p1.timestampMs = 1_700_000_000_000L; p1.horizontalAccuracyM = 5f; p1.speedMs = 12f;

        LocationPointEntity p2 = new LocationPointEntity("j-123");
        p2.sequence = 2; p2.latitude = 23.8203; p2.longitude = 90.4225;
        p2.hasAltitude = true; p2.altitudeM = 20; p2.smoothedAltitudeM = 18;
        p2.timestampMs = 1_700_000_060_000L; p2.horizontalAccuracyM = 6f; p2.speedMs = 15f;
        return Arrays.asList(p1, p2);
    }

    @Test
    public void testGpxExport() {
        JourneyEntity j = sampleJourney();
        BookmarkEntity b = new BookmarkEntity("b1", j.id);
        b.title = "Fuel Stop"; b.category = BookmarkCategory.FUEL; b.latitude = 23.815; b.longitude = 90.417;
        StopEntity s = new StopEntity("s1", j.id);
        s.name = "Tea Break"; s.latitude = 23.818; s.longitude = 90.420; s.arrivalTimeMs = 1_700_000_030_000L;

        String gpx = GpxExporter.export(j, samplePoints(), Collections.singletonList(s), Collections.singletonList(b));
        assertTrue(gpx.contains("<gpx version=\"1.1\""));
        assertTrue(gpx.contains("Morning Ride &amp; Hills"));
        assertTrue(gpx.contains("<trkpt lat=\"23.8103000\" lon=\"90.4125000\">"));
        assertTrue(gpx.contains("<name>Fuel Stop</name>"));
        assertTrue(gpx.contains("<name>Tea Break</name>"));
    }

    @Test
    public void testKmlExport() {
        JourneyEntity j = sampleJourney();
        String kml = KmlExporter.export(j, samplePoints(), Collections.emptyList(), Collections.emptyList());
        assertTrue(kml.contains("<kml xmlns=\"http://www.opengis.net/kml/2.2\">"));
        assertTrue(kml.contains("<LineString>"));
        assertTrue(kml.contains("90.4125000,23.8103000"));
        assertTrue(kml.contains("<name>Start</name>"));
        assertTrue(kml.contains("<name>Finish</name>"));
    }

    @Test
    public void testCsvExport() {
        String csv = CsvExporter.export(samplePoints());
        assertTrue(csv.startsWith("sequence,timestamp_ms,timestamp_utc,latitude,longitude"));
        assertTrue(csv.contains("23.8103000,90.4125000"));
        assertEquals(3, csv.trim().split("\n").length);
    }

    @Test
    public void testJsonExport() throws Exception {
        JourneyNoteEntity note = new JourneyNoteEntity("n1", "j-123");
        note.title = "Road"; note.content = "Smooth highway";
        String json = JsonExporter.export(sampleJourney(), samplePoints(),
                Collections.emptyList(), Collections.emptyList(), Collections.singletonList(note));
        assertTrue(json.contains("\"format\": \"trailvault_journey_v1\""));
        assertTrue(json.contains("Smooth highway"));
    }
}
