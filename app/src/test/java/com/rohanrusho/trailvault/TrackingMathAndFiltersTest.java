package com.rohanrusho.trailvault;

import com.rohanrusho.trailvault.data.db.entity.StopEntity;
import com.rohanrusho.trailvault.tracking.filter.ElevationSmoother;
import com.rohanrusho.trailvault.tracking.filter.GpsPointFilter;
import com.rohanrusho.trailvault.tracking.filter.StopDetector;
import com.rohanrusho.trailvault.tracking.math.GeoCalculator;
import com.rohanrusho.trailvault.tracking.model.GpsFix;
import com.rohanrusho.trailvault.tracking.model.GpsSignalStatus;

import org.junit.Test;

import static org.junit.Assert.*;

public class TrackingMathAndFiltersTest {

    @Test
    public void testGeoDistanceAndBearing() {
        // Dhaka ~1 km north
        double d = GeoCalculator.distanceMeters(23.8103, 90.4125, 23.8193, 90.4125);
        assertEquals(1000.8, d, 5.0);
        float bearing = GeoCalculator.bearingDegrees(23.8103, 90.4125, 23.8193, 90.4125);
        assertEquals(0f, bearing, 1.5f);
        assertEquals("N", GeoCalculator.cardinalDirection(bearing));
        assertEquals("E", GeoCalculator.cardinalDirection(90f));
        assertEquals("SW", GeoCalculator.cardinalDirection(225f));
    }

    @Test
    public void testCoordinateValidation() {
        assertTrue(GeoCalculator.isValidCoordinate(23.8103, 90.4125));
        assertFalse(GeoCalculator.isValidCoordinate(0.0, 0.0));
        assertFalse(GeoCalculator.isValidCoordinate(91.0, 0.0));
        assertFalse(GeoCalculator.isValidCoordinate(Double.NaN, 90.0));
        assertFalse(GeoCalculator.isValidCoordinate(10.0, 181.0));
    }

    @Test
    public void testGpsPointFilterGuardsAndStationary() {
        GpsPointFilter filter = new GpsPointFilter(25f, 3f, 80f);

        GpsFix first = new GpsFix(23.8100, 90.4100, true, 12.0, 6f, false, 0f, true, 10f, true, 0f, 1000L, "gps");
        assertEquals(GpsSignalStatus.STRONG, filter.evaluateSignal(first));
        assertTrue(filter.evaluate(first, null).accepted);

        // Low accuracy rejected
        GpsFix badAcc = new GpsFix(23.8101, 90.4101, false, 0, 50f, false, 0, false, 0, false, 0, 3000L, "gps");
        GpsPointFilter.FilterDecision dAcc = filter.evaluate(badAcc, first);
        assertFalse(dAcc.accepted);
        assertEquals("low_accuracy", dAcc.reason);

        // Non-monotonic timestamp rejected
        GpsFix oldTs = new GpsFix(23.8101, 90.4101, false, 0, 5f, false, 0, false, 0, false, 0, 1000L, "gps");
        assertFalse(filter.evaluate(oldTs, first).accepted);

        // Impossible jump rejected (~11 km in 1 second)
        GpsFix jump = new GpsFix(23.9100, 90.4100, false, 0, 5f, false, 0, false, 0, false, 0, 2000L, "gps");
        GpsPointFilter.FilterDecision dJump = filter.evaluate(jump, first);
        assertFalse(dJump.accepted);
        assertEquals("speed_spike", dJump.reason);

        // Stationary point preserved for elevation/timing with zero distance delta
        GpsFix still = new GpsFix(23.810005, 90.410005, true, 12.5, 5f, false, 0, true, 0.1f, false, 0, 3000L, "gps");
        GpsPointFilter.FilterDecision dStill = filter.evaluate(still, first);
        assertTrue(dStill.accepted);
        assertTrue(dStill.isStationary);
        assertEquals(0.0, dStill.distanceFromLastM, 0.001);
    }

    @Test
    public void testElevationSmootherHysteresis() {
        ElevationSmoother s = new ElevationSmoother(0.5f, 3.0f);
        s.addSample(100.0);
        // Tiny noise within hysteresis should not count as climb
        s.addSample(101.0);
        s.addSample(99.5);
        assertEquals(0.0, s.getTotalAscent(), 0.01);
        assertEquals(0.0, s.getTotalDescent(), 0.01);

        // Real climb
        s.addSample(115.0);
        s.addSample(120.0);
        assertTrue(s.getTotalAscent() > 8.0);
    }

    @Test
    public void testStopDetector() {
        StopDetector detector = new StopDetector(true, 18f, 60);
        assertNull(detector.onFix("j1", 23.8100, 90.4100, 0L));
        assertNull(detector.onFix("j1", 23.81001, 90.41001, 30_000L));
        StopEntity detected = detector.onFix("j1", 23.81002, 90.41001, 90_000L);
        assertNotNull(detected);
        assertEquals(90_000L, detected.durationMs);
        assertTrue(detector.isCurrentlyStopped());

        // Move far away -> finalize stop
        StopEntity finished = detector.onFix("j1", 23.8150, 90.4150, 120_000L);
        assertNotNull(finished);
        assertFalse(detector.isCurrentlyStopped());
    }
}
