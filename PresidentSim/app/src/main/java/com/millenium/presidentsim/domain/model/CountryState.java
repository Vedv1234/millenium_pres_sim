package com.millenium.presidentsim.domain.model;

import java.util.ArrayList;
import java.util.List;

public class CountryState {
    public Country country;
    public long treasury;
    public long gdp;
    public int military;
    public int approval;
    public List<Building> buildings = new ArrayList<>();
    public List<BuildOrder> buildQueue = new ArrayList<>();
    public List<String> researched = new ArrayList<>();
    public List<ResearchProgress> researchQueue = new ArrayList<>();

    public CountryState() {}
    public CountryState(Country c, long treasury) {
        this.country = c;
        this.treasury = treasury;
        this.gdp = c.baseGdp;
        this.military = c.baseMilitary;
        this.approval = c.baseApproval;
    }
}
