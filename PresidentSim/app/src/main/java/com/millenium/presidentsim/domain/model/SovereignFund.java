package com.millenium.presidentsim.domain.model;

public class SovereignFund {
    public long balance;
    public int lastDepositMonth = -999;  // for 3-month lockup on withdrawal

    public SovereignFund() {}
}
