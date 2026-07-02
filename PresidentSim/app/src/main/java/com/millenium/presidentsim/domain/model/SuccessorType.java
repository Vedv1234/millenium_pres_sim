package com.millenium.presidentsim.domain.model;

public enum SuccessorType {
    MILITARY("Military VP", "+10 military/yr. Saves you from assassination."),
    DIPLOMAT("Diplomat VP", "+5 relations with all/yr. Saves you from assassination."),
    ECONOMIST("Economist VP", "+$500K GDP/mo. Saves you from assassination."),
    POPULIST("Populist VP", "+2 approval/mo. Saves you from assassination.");

    public final String label;
    public final String description;

    SuccessorType(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
