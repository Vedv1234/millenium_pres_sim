package com.millenium.presidentsim.domain.model;

public enum TariffLevel {
    FREE_TRADE ("Free Trade",  0,   0,  -5),  // inflationDelta, gdpProtectPct, relationPenaltyPerTradeTreaty
    LOW        ("Low (10%)",  +1,  10,  -2),
    MEDIUM     ("Medium (25%)", +2, 25, -5),
    HIGH       ("High (50%)",  +4, 50, -10);

    public final String label;
    public final int inflationPush;        // added to inflation per tick
    public final int gdpProtectionPct;     // % of sanction/embargo GDP drain negated
    public final int relationPenaltyPerPartner; // applied once when set

    TariffLevel(String label, int inflationPush, int gdpProtectPct, int relPenalty) {
        this.label = label;
        this.inflationPush = inflationPush;
        this.gdpProtectionPct = gdpProtectPct;
        this.relationPenaltyPerPartner = relPenalty;
    }
}
