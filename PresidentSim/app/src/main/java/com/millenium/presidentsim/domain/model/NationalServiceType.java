package com.millenium.presidentsim.domain.model;

public enum NationalServiceType {
    NONE("None", "No national service program."),
    VOLUNTARY("Voluntary", "+15 mil/yr, +2 edu/mo, $500K/mo."),
    MANDATORY("Mandatory", "+30 mil/yr, +3 edu/mo, $1M/mo, -5 approval.");

    public final String label;
    public final String description;

    NationalServiceType(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
