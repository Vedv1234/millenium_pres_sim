package com.millenium.presidentsim.domain.engine;

public enum EspionageOp {
    SPY     ("Spy on Target",   500_000L,  60),  // cost, base success %
    SABOTAGE("Sabotage Factory",1_500_000L,40),
    STEAL   ("Steal Tech",      2_500_000L,30);

    public final String label;
    public final long cost;
    public final int baseSuccessPct;

    EspionageOp(String label, long cost, int baseSuccessPct) {
        this.label = label;
        this.cost = cost;
        this.baseSuccessPct = baseSuccessPct;
    }
}
