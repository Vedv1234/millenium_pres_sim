package com.millenium.presidentsim.domain.model;

/**
 * Catalogue of all building types the player (and AI countries) can construct.
 * Stats are tuned for an early-game economy starting around $50M treasury.
 */
public enum BuildingType {
    COAL_PLANT     ("Coal Plant",        2_000_000L,  80_000L,  250_000L, -2,  0, 3, "Energy"),
    SOLAR_FARM     ("Solar Farm",        3_000_000L,  40_000L,  180_000L, +3,  0, 4, "Energy"),
    GOLD_MINE      ("Gold Mine",         4_500_000L, 120_000L,  500_000L, -1,  0, 6, "Resource"),
    OIL_REFINERY   ("Oil Refinery",      5_000_000L, 150_000L,  600_000L, -3,  0, 5, "Resource"),
    HOSPITAL       ("Hospital",          1_500_000L,  90_000L,   90_000L, +6,  0, 4, "Civic"),
    UNIVERSITY     ("University",        2_500_000L, 110_000L,  140_000L, +5,  0, 6, "Civic"),
    GARDEN         ("Public Garden",       400_000L,  20_000L,   30_000L, +2,  0, 2, "Civic"),
    TOURISM_HUB    ("Tourism Hub",       2_200_000L,  70_000L,  300_000L, +3,  0, 5, "Commerce"),
    AIRLINE        ("National Airline",  6_000_000L, 200_000L,  700_000L, +1,  0, 7, "Commerce"),
    PORT           ("Sea Port",          4_000_000L, 130_000L,  450_000L, +1,  0, 6, "Commerce"),
    MILITARY_BASE  ("Military Base",     5_500_000L, 220_000L,        0L, -1, 25, 5, "Military"),
    NAVAL_BASE     ("Naval Base",        7_500_000L, 280_000L,        0L, -1, 35, 7, "Military"),
    INTEL_AGENCY   ("Intelligence HQ",   3_000_000L, 150_000L,        0L,  0, 10, 4, "Military"),
    RESEARCH_LAB   ("Research Lab",      3_500_000L, 130_000L,  100_000L, +2,  0, 5, "Science"),
    SPACE_CENTER   ("Space Center",     12_000_000L, 400_000L,  200_000L, +8,  5,12, "Science"),
    NUCLEAR_SILO   ("Nuclear Silo",     10_000_000L, 300_000L,        0L, -2, 40, 8, "Military");

    public final String displayName;
    public final long cost;
    public final long upkeep;
    public final long gdpBoost;
    public final int approvalDelta;
    public final int militaryBoost;
    public final int buildMonths;
    public final String category;

    BuildingType(String displayName, long cost, long upkeep, long gdpBoost,
                 int approvalDelta, int militaryBoost, int buildMonths, String category) {
        this.displayName = displayName;
        this.cost = cost;
        this.upkeep = upkeep;
        this.gdpBoost = gdpBoost;
        this.approvalDelta = approvalDelta;
        this.militaryBoost = militaryBoost;
        this.buildMonths = buildMonths;
        this.category = category;
    }
}
