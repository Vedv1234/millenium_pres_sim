package com.millenium.presidentsim.domain.model;

public class BuildOrder {
    public BuildingType type;
    public int finishOnMonth;

    public BuildOrder() {}
    public BuildOrder(BuildingType type, int finishOnMonth) {
        this.type = type;
        this.finishOnMonth = finishOnMonth;
    }
}
