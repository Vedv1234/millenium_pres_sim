package com.millenium.presidentsim.domain.model;

public class Sanction {
    public String targetId;
    public int startedMonth;

    public Sanction() {}
    public Sanction(String targetId, int startedMonth) {
        this.targetId = targetId;
        this.startedMonth = startedMonth;
    }
}
