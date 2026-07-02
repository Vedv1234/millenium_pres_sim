package com.millenium.presidentsim.domain.model;

public enum SpaceMilestone {
    SATELLITE   ("Satellite Launch", 3_000_000L, 6,  +8, 500_000L),
    MOON_LANDING("Moon Landing",     8_000_000L, 12, +15, 1_500_000L),
    MARS_COLONY ("Mars Colony",     15_000_000L, 18, +25, 3_000_000L);

    public final String label;
    public final long cost;
    public final int monthsToComplete;
    public final int approvalBoost;
    public final long gdpBoost;

    SpaceMilestone(String label, long cost, int months, int approvalBoost, long gdpBoost) {
        this.label = label;
        this.cost = cost;
        this.monthsToComplete = months;
        this.approvalBoost = approvalBoost;
        this.gdpBoost = gdpBoost;
    }
}
