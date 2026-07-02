package com.millenium.presidentsim.domain.model;

public enum LegacyProject {
    GREAT_WALL      ("Great Wall",       25_000_000L, 36, "Military +200, border security blocks 50% of rebellions."),
    NATIONAL_RAILWAY("National Railway", 20_000_000L, 42, "All trade route income +50%, GDP +$2M/mo permanent."),
    DIGITAL_NATION  ("Digital Nation",   18_000_000L, 30, "Education +30, research 30% faster, cyber ops free."),
    GREEN_REVOLUTION("Green Revolution", 22_000_000L, 48, "Pollution forced to 0 permanently, approval +10, tourism +50%.");

    public final String label;
    public final long cost;
    public final int months;
    public final String reward;

    LegacyProject(String label, long cost, int months, String reward) {
        this.label = label;
        this.cost = cost;
        this.months = months;
        this.reward = reward;
    }
}
