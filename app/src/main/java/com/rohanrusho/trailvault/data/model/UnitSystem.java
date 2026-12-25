package com.rohanrusho.trailvault.data.model;

public enum UnitSystem {
    METRIC("Metric (km, m, km/h)"),
    IMPERIAL("Imperial (mi, ft, mph)");

    private final String displayName;

    UnitSystem(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}
