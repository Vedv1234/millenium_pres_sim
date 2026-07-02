package com.millenium.presidentsim.domain.model;

public class PoliticalParty {
    public String name;
    public int power;  // 0..100; at 70+ forces concessions

    public PoliticalParty() {}
    public PoliticalParty(String name, int power) {
        this.name = name;
        this.power = power;
    }
}
