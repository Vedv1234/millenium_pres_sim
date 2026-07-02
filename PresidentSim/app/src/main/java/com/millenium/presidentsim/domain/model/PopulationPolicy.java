package com.millenium.presidentsim.domain.model;

public enum PopulationPolicy {
    NEUTRAL("Neutral", "No intervention in population growth."),
    PRO_NATALIST("Pro-Natalist", "Incentivize births. +pop growth, $1M/mo cost."),
    ONE_CHILD("One-Child", "Restrict births. -pop growth, saves food/water.");

    public final String label;
    public final String description;

    PopulationPolicy(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
