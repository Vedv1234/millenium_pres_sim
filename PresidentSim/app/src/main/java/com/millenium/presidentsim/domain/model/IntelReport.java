package com.millenium.presidentsim.domain.model;

public class IntelReport {
    public String targetId;
    public int gatheredMonth;
    public long treasury;
    public int military;
    public int buildingCount;
    public int researchCount;
    public String note;

    public IntelReport() {}
    public IntelReport(String targetId, int month, CountryState target) {
        this.targetId = targetId;
        this.gatheredMonth = month;
        this.treasury = target.treasury;
        this.military = target.military;
        this.buildingCount = target.buildings.size();
        this.researchCount = target.researched.size();
    }
    public IntelReport(String targetId, int month, String note) {
        this.targetId = targetId;
        this.gatheredMonth = month;
        this.note = note;
    }

    public boolean isExpired(int currentMonth) { return currentMonth - gatheredMonth > 12; }
}
