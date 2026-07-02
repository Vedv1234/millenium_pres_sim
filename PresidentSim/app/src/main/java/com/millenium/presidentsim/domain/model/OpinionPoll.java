package com.millenium.presidentsim.domain.model;

public class OpinionPoll {
    public int month;
    public String weakestFaction;   // "Workers", "Business", "Military", "Intellectuals"
    public String demand;           // e.g. "Build more hospitals", "Lower taxes"

    public OpinionPoll() {}
    public OpinionPoll(int month, String weakestFaction, String demand) {
        this.month = month;
        this.weakestFaction = weakestFaction;
        this.demand = demand;
    }
}
