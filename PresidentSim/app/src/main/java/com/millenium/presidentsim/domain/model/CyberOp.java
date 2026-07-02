package com.millenium.presidentsim.domain.model;

public enum CyberOp {
    DISRUPT_ECONOMY("Disrupt Economy",  1_500_000L, "Target loses 5% GDP for this turn."),
    STEAL_FUNDS    ("Steal Funds",      2_000_000L, "Siphon $2M from target treasury."),
    DISABLE_MILITARY("Disable Comms",   2_500_000L, "Target military -50 for 1 turn.");

    public final String label;
    public final long cost;
    public final String description;

    CyberOp(String label, long cost, String description) {
        this.label = label;
        this.cost = cost;
        this.description = description;
    }
}
