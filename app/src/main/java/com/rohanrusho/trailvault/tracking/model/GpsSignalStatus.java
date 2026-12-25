package com.rohanrusho.trailvault.tracking.model;

public enum GpsSignalStatus {
    OFF("GPS Off"),
    SEARCHING("Searching"),
    WEAK("Weak Signal"),
    GOOD("Good Fix"),
    STRONG("Strong Fix"),
    PERMISSION_REQUIRED("Permission Needed");

    private final String label;

    GpsSignalStatus(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }
}
