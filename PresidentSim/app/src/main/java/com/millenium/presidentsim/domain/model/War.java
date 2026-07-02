package com.millenium.presidentsim.domain.model;

public class War {
    public String opponentId;
    public int startedMonth;
    public int playerWarScore;   // -100..100; >70 = player victory, <-70 = player defeat
    public int battlesFought;

    public War() {}
    public War(String opponentId, int startedMonth) {
        this.opponentId = opponentId;
        this.startedMonth = startedMonth;
    }
}
