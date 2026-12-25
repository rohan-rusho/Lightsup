package com.rohanrusho.trailvault.data.repository;

import com.rohanrusho.trailvault.data.db.TrailVaultDatabase;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.db.entity.LocationPointEntity;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.util.DateUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Derives all analytics, chart buckets, and distribution metrics directly from Room records.
 */
public class StatisticsRepository {

    public static class BarEntry {
        public final String label;
        public final double value;

        public BarEntry(String label, double value) {
            this.label = label;
            this.value = value;
        }
    }

    public static class AnalyticsReport {
        public int totalJourneys;
        public double totalDistanceM;
        public long totalMovingTimeMs;
        public long totalElapsedTimeMs;
        public double avgDistanceM;
        public long avgDurationMs;
        public double maxSpeedMs;
        public double totalAscentM;
        public double totalDescentM;
        public int totalPoints;

        public List<BarEntry> dailyDistance = new ArrayList<>();
        public List<BarEntry> weeklyDistance = new ArrayList<>();
        public List<BarEntry> monthlyDistance = new ArrayList<>();
        public Map<JourneyType, Double> distanceByType = new EnumMap<>(JourneyType.class);
        public List<Float> latestSpeedProfileMs = new ArrayList<>();
        public List<Float> latestElevationProfileM = new ArrayList<>();
        public String latestJourneyName = "";
    }

    private final TrailVaultDatabase db;

    public StatisticsRepository(TrailVaultDatabase db) {
        this.db = db;
    }

    public AnalyticsReport computeReportSync(long fromMs, long toMs) {
        List<JourneyEntity> journeys = db.journeyDao().getCompletedInRangeSync(fromMs, toMs);
        AnalyticsReport report = new AnalyticsReport();
        report.totalJourneys = journeys.size();

        Map<String, Double> dailyMap = new LinkedHashMap<>();
        Map<String, Double> weeklyMap = new LinkedHashMap<>();
        Map<String, Double> monthlyMap = new LinkedHashMap<>();

        SimpleDateFormat dayFmt = new SimpleDateFormat("MM/dd", Locale.US);
        SimpleDateFormat monthFmt = new SimpleDateFormat("MMM", Locale.US);

        Calendar cal = Calendar.getInstance();
        // Pre-seed last 7 days labels for clean chart when sparse
        if (toMs - fromMs <= 32L * 86_400_000L) {
            long startDay = DateUtils.startOfDay(Math.max(fromMs, toMs - 6L * 86_400_000L));
            for (int i = 0; i < 7; i++) {
                long d = startDay + i * 86_400_000L;
                dailyMap.put(dayFmt.format(d), 0.0);
            }
        }

        for (int i = journeys.size() - 1; i >= 0; i--) {
            JourneyEntity j = journeys.get(i);
            report.totalDistanceM += j.totalDistanceM;
            report.totalMovingTimeMs += j.movingDurationMs;
            report.totalElapsedTimeMs += j.totalDurationMs;
            report.totalAscentM += j.totalAscentM;
            report.totalDescentM += j.totalDescentM;
            report.totalPoints += j.acceptedPointCount;
            if (j.maxSpeedMs > report.maxSpeedMs) report.maxSpeedMs = j.maxSpeedMs;

            double prevType = report.distanceByType.containsKey(j.type) ? report.distanceByType.get(j.type) : 0.0;
            report.distanceByType.put(j.type, prevType + j.totalDistanceM);

            String dayKey = dayFmt.format(j.startTimeMs);
            dailyMap.put(dayKey, (dailyMap.containsKey(dayKey) ? dailyMap.get(dayKey) : 0.0) + j.totalDistanceM);

            cal.setTimeInMillis(j.startTimeMs);
            String weekKey = "W" + cal.get(Calendar.WEEK_OF_YEAR);
            weeklyMap.put(weekKey, (weeklyMap.containsKey(weekKey) ? weeklyMap.get(weekKey) : 0.0) + j.totalDistanceM);

            String monthKey = monthFmt.format(j.startTimeMs);
            monthlyMap.put(monthKey, (monthlyMap.containsKey(monthKey) ? monthlyMap.get(monthKey) : 0.0) + j.totalDistanceM);
        }

        if (report.totalJourneys > 0) {
            report.avgDistanceM = report.totalDistanceM / report.totalJourneys;
            report.avgDurationMs = report.totalElapsedTimeMs / report.totalJourneys;

            // Load speed & elevation profiles for the most recent journey in range
            JourneyEntity latest = journeys.get(0);
            report.latestJourneyName = latest.name;
            List<LocationPointEntity> pts = db.locationPointDao().getAcceptedForJourneySync(latest.id);
            int step = Math.max(1, pts.size() / 60);
            for (int i = 0; i < pts.size(); i += step) {
                LocationPointEntity p = pts.get(i);
                report.latestSpeedProfileMs.add(Math.max(0f, p.speedMs));
                if (p.hasAltitude) {
                    report.latestElevationProfileM.add((float) p.smoothedAltitudeM);
                }
            }
        }

        for (Map.Entry<String, Double> e : dailyMap.entrySet()) {
            report.dailyDistance.add(new BarEntry(e.getKey(), e.getValue()));
        }
        for (Map.Entry<String, Double> e : weeklyMap.entrySet()) {
            report.weeklyDistance.add(new BarEntry(e.getKey(), e.getValue()));
        }
        for (Map.Entry<String, Double> e : monthlyMap.entrySet()) {
            report.monthlyDistance.add(new BarEntry(e.getKey(), e.getValue()));
        }
        return report;
    }
}
