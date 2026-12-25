package com.rohanrusho.trailvault.data.model;

/**
 * Supported journey activity types.
 */
public enum JourneyType {
    MOTORCYCLE("Motorcycle"),
    CAR("Car"),
    BICYCLE("Bicycle"),
    WALKING("Walking"),
    HIKING("Hiking"),
    RUNNING("Running"),
    OTHER("Other");

    private final String displayName;

    JourneyType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static JourneyType fromName(String name) {
        if (name == null) return MOTORCYCLE;
        for (JourneyType t : values()) {
            if (t.name().equalsIgnoreCase(name) || t.displayName.equalsIgnoreCase(name)) {
                return t;
            }
        }
        return OTHER;
    }
}
