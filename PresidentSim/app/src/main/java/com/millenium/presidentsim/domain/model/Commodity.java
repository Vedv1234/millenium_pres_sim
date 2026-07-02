package com.millenium.presidentsim.domain.model;

public enum Commodity {
    OIL       ("Oil",         80_000L),
    GOLD      ("Gold",       120_000L),
    RARE_EARTH("Rare Earths",150_000L);

    public final String label;
    public final long basePrice;  // per unit base price (fluctuates ±40%)

    Commodity(String label, long basePrice) {
        this.label = label;
        this.basePrice = basePrice;
    }
}
