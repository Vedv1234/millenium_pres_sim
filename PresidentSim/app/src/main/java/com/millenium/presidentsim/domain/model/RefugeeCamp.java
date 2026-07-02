package com.millenium.presidentsim.domain.model;

public class RefugeeCamp {
    public String sourceCountryId;
    public int builtMonth;
    public long monthlyUpkeep = 200_000L;

    public RefugeeCamp() {}
    public RefugeeCamp(String sourceCountryId, int builtMonth) {
        this.sourceCountryId = sourceCountryId;
        this.builtMonth = builtMonth;
    }
}
