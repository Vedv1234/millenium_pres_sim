package com.millenium.presidentsim.domain.model;

public class EventChoice {
    public String label;
    public long treasuryDelta;
    public int approvalDelta;
    public int militaryDelta;
    public int relationDeltaAll;

    public EventChoice() {}
    public EventChoice(String label) { this.label = label; }

    public EventChoice treasury(long v) { this.treasuryDelta = v; return this; }
    public EventChoice approval(int v) { this.approvalDelta = v; return this; }
    public EventChoice military(int v) { this.militaryDelta = v; return this; }
    public EventChoice relAll(int v) { this.relationDeltaAll = v; return this; }
}
