package com.rohanrusho.trailvault.data.model;

/**
 * Aggregated metrics queried directly from Room for the Home dashboard.
 */
public class DashboardSummary {
    public int totalJourneys;
    public double totalDistanceM;
    public long totalDurationMs;
    public int totalPoints;
}
