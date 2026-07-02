package com.millenium.presidentsim.domain.model;

public enum CreditRating {
    AAA("AAA", 300,  -15),   // bps interest bonus, treaty threshold relax
    AA ("AA",  400,  -10),
    A  ("A",   500,   0),
    BBB("BBB", 700,  +5),
    BB ("BB",  1000, +10),
    B  ("B",   1500, +15),
    D  ("D",   3000, +30);   // junk — loans cost 30% interest, treaties much harder

    public final String label;
    public final int loanRateBps;
    public final int treatyPenalty;

    CreditRating(String label, int loanRateBps, int treatyPenalty) {
        this.label = label;
        this.loanRateBps = loanRateBps;
        this.treatyPenalty = treatyPenalty;
    }
}
