package com.rohanrusho.trailvault.util;

import com.rohanrusho.trailvault.data.model.JourneyType;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class DateUtils {

    private DateUtils() {}

    public static String formatDate(long epochMs) {
        return new SimpleDateFormat("MMM d, yyyy", Locale.US).format(new Date(epochMs));
    }

    public static String formatShortDate(long epochMs) {
        return new SimpleDateFormat("MMM d", Locale.US).format(new Date(epochMs));
    }

    public static String formatDateTime(long epochMs) {
        return new SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US).format(new Date(epochMs));
    }

    public static String formatTime(long epochMs) {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(epochMs));
    }

    public static String formatIso8601Utc(long epochMs) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(new Date(epochMs));
    }

    public static String formatFileTimestamp(long epochMs) {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date(epochMs));
    }

    public static String generateJourneyName(JourneyType type, long startTimeMs) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(startTimeMs);
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        String partOfDay;
        if (hour < 5) partOfDay = "Night";
        else if (hour < 12) partOfDay = "Morning";
        else if (hour < 17) partOfDay = "Afternoon";
        else if (hour < 21) partOfDay = "Evening";
        else partOfDay = "Night";
        return partOfDay + " " + type.getDisplayName() + " · " + formatShortDate(startTimeMs);
    }

    public static String getGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good morning";
        if (hour < 17) return "Good afternoon";
        return "Good evening";
    }

    public static long startOfDay(long epochMs) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(epochMs);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }
}
