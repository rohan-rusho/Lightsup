package com.rohanrusho.trailvault.data.model;

public enum ThemeMode {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark");

    private final String displayName;

    ThemeMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}
