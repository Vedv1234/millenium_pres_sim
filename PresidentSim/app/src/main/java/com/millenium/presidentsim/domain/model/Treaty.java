package com.millenium.presidentsim.domain.model;

public class Treaty {
    public TreatyType type;
    public String withCountryId;
    public int signedMonth;
    public long gdpBonus;
    public int relationBonus;

    public Treaty() {}
    public Treaty(TreatyType type, String withCountryId, int signedMonth,
                  long gdpBonus, int relationBonus) {
        this.type = type;
        this.withCountryId = withCountryId;
        this.signedMonth = signedMonth;
        this.gdpBonus = gdpBonus;
        this.relationBonus = relationBonus;
    }
}
