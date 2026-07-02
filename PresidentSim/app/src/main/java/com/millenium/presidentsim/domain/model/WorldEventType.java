package com.millenium.presidentsim.domain.model;

public enum WorldEventType {
    OLYMPICS  ("Summer Olympics",  20_000_000L, 15, 10, 12_000_000L),
    WORLD_CUP ("World Cup",        15_000_000L, 12,  8,  9_000_000L),
    WORLD_EXPO("World Expo",       10_000_000L,  8,  6,  6_000_000L);

    public final String label;
    public final long cost;
    public final int approvalBoost;
    public final int globalRelationBoost;
    public final long tourismRevenue;

    WorldEventType(String label, long cost, int approvalBoost, int globalRelationBoost, long tourismRevenue) {
        this.label = label;
        this.cost = cost;
        this.approvalBoost = approvalBoost;
        this.globalRelationBoost = globalRelationBoost;
        this.tourismRevenue = tourismRevenue;
    }
}
