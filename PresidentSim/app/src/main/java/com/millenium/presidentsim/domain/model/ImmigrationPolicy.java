package com.millenium.presidentsim.domain.model;

public enum ImmigrationPolicy {
    OPEN("Open Borders", "+population growth & labor, but more faction tension."),
    BALANCED("Balanced", "Moderate growth, stable factions."),
    CLOSED("Closed", "Slow growth, pleases nativists, labor shortage risk.");

    public final String label;
    public final String description;

    ImmigrationPolicy(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
