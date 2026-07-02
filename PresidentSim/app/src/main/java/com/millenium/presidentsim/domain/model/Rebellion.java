package com.millenium.presidentsim.domain.model;

public class Rebellion {
    public int startedMonth;
    public int strength;  // 0..100; grows each month if unaddressed

    public Rebellion() {}
    public Rebellion(int startedMonth) {
        this.startedMonth = startedMonth;
        this.strength = 20;
    }
}
