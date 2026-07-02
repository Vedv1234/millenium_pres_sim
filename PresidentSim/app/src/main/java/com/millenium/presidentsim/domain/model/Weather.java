package com.millenium.presidentsim.domain.model;

public enum Weather {
    CLEAR        ("Clear Skies",   0,    0,   0),
    DROUGHT      ("Drought",      -2,  +1,  -5),   // gdpPctDelta, buildSpeedPenalty (months), milDelta
    MONSOON      ("Monsoon",      -1,  +2, -10),
    HARSH_WINTER ("Harsh Winter", -3,  +1, -15),
    HEATWAVE     ("Heatwave",     -1,   0,  -5);

    public final String label;
    public final int gdpPctDelta;       // applied as gdp * pct / 1000 per month
    public final int buildDelayMonths;  // adds to any build finishing this turn
    public final int militaryDelta;     // applied once when weather starts

    Weather(String label, int gdpPctDelta, int buildDelay, int milDelta) {
        this.label = label;
        this.gdpPctDelta = gdpPctDelta;
        this.buildDelayMonths = buildDelay;
        this.militaryDelta = milDelta;
    }
}
