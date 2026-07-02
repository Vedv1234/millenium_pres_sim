package com.millenium.presidentsim.domain.model;

public enum Difficulty {
    EASY  ("Easy",   75_000_000L, 8,   3,  60),
    NORMAL("Normal", 50_000_000L, 18,  5,  40),
    HARD  ("Hard",   30_000_000L, 28,  8,  25);

    public final String label;
    public final long startingTreasury;
    public final int eventChancePct;       // per-turn % chance of spawning an event
    public final int aiWarRollPct;         // AI hostile-war roll cutoff
    public final int electionThreshold;    // approval % needed to win re-election

    Difficulty(String label, long startingTreasury, int eventChancePct,
               int aiWarRollPct, int electionThreshold) {
        this.label = label;
        this.startingTreasury = startingTreasury;
        this.eventChancePct = eventChancePct;
        this.aiWarRollPct = aiWarRollPct;
        this.electionThreshold = electionThreshold;
    }
}
