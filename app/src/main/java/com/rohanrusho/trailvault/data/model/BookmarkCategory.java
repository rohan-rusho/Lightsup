package com.rohanrusho.trailvault.data.model;

/**
 * User-selectable bookmark categories.
 */
public enum BookmarkCategory {
    REST("Rest"),
    FUEL("Fuel"),
    FOOD("Food"),
    HOTEL("Hotel"),
    SCENIC_SPOT("Scenic Spot"),
    PHOTO_LOCATION("Photo Location"),
    CUSTOM("Custom");

    private final String displayName;

    BookmarkCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static BookmarkCategory fromName(String name) {
        if (name == null) return CUSTOM;
        for (BookmarkCategory c : values()) {
            if (c.name().equalsIgnoreCase(name) || c.displayName.equalsIgnoreCase(name)) {
                return c;
            }
        }
        return CUSTOM;
    }
}
