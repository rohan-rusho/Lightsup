package com.rohanrusho.trailvault.data.db;

import androidx.room.TypeConverter;

import com.rohanrusho.trailvault.data.model.BookmarkCategory;
import com.rohanrusho.trailvault.data.model.JourneyStatus;
import com.rohanrusho.trailvault.data.model.JourneyType;
import com.rohanrusho.trailvault.data.model.ThemeMode;
import com.rohanrusho.trailvault.data.model.TrackingMode;
import com.rohanrusho.trailvault.data.model.UnitSystem;

/**
 * Room type converters for TrailVault enums.
 */
public class Converters {

    @TypeConverter
    public static String fromJourneyType(JourneyType v) {
        return v == null ? JourneyType.OTHER.name() : v.name();
    }

    @TypeConverter
    public static JourneyType toJourneyType(String v) {
        return v == null ? JourneyType.OTHER : JourneyType.fromName(v);
    }

    @TypeConverter
    public static String fromJourneyStatus(JourneyStatus v) {
        return v == null ? JourneyStatus.COMPLETED.name() : v.name();
    }

    @TypeConverter
    public static JourneyStatus toJourneyStatus(String v) {
        if (v == null) return JourneyStatus.COMPLETED;
        try {
            return JourneyStatus.valueOf(v);
        } catch (IllegalArgumentException e) {
            return JourneyStatus.COMPLETED;
        }
    }

    @TypeConverter
    public static String fromBookmarkCategory(BookmarkCategory v) {
        return v == null ? BookmarkCategory.CUSTOM.name() : v.name();
    }

    @TypeConverter
    public static BookmarkCategory toBookmarkCategory(String v) {
        return BookmarkCategory.fromName(v);
    }

    @TypeConverter
    public static String fromTrackingMode(TrackingMode v) {
        return v == null ? TrackingMode.HIGH_ACCURACY.name() : v.name();
    }

    @TypeConverter
    public static TrackingMode toTrackingMode(String v) {
        if (v == null) return TrackingMode.HIGH_ACCURACY;
        try {
            return TrackingMode.valueOf(v);
        } catch (IllegalArgumentException e) {
            return TrackingMode.HIGH_ACCURACY;
        }
    }

    @TypeConverter
    public static String fromUnitSystem(UnitSystem v) {
        return v == null ? UnitSystem.METRIC.name() : v.name();
    }

    @TypeConverter
    public static UnitSystem toUnitSystem(String v) {
        if (v == null) return UnitSystem.METRIC;
        try {
            return UnitSystem.valueOf(v);
        } catch (IllegalArgumentException e) {
            return UnitSystem.METRIC;
        }
    }

    @TypeConverter
    public static String fromThemeMode(ThemeMode v) {
        return v == null ? ThemeMode.DARK.name() : v.name();
    }

    @TypeConverter
    public static ThemeMode toThemeMode(String v) {
        if (v == null) return ThemeMode.DARK;
        try {
            return ThemeMode.valueOf(v);
        } catch (IllegalArgumentException e) {
            return ThemeMode.DARK;
        }
    }
}
