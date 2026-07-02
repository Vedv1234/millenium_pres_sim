package com.millenium.presidentsim.domain.model;

public class NaturalDeposit {
    public String name;       // e.g. "Rare Earth Deposit", "Offshore Oil Field"
    public long monthlyGdp;   // passive GDP added monthly
    public int discoveredMonth;

    public NaturalDeposit() {}
    public NaturalDeposit(String name, long monthlyGdp, int discoveredMonth) {
        this.name = name;
        this.monthlyGdp = monthlyGdp;
        this.discoveredMonth = discoveredMonth;
    }
}
