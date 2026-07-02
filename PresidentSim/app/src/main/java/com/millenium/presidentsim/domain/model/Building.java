package com.millenium.presidentsim.domain.model;

public class Building {
    public BuildingType type;
    public int completedMonth;
    public boolean active = true;

    public Building() {}
    public Building(BuildingType type, int completedMonth) {
        this.type = type;
        this.completedMonth = completedMonth;
    }
}
