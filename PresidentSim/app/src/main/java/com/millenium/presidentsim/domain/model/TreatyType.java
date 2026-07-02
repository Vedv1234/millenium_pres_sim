package com.millenium.presidentsim.domain.model;

public enum TreatyType {
    NON_AGGRESSION("Non-Aggression Pact"),
    DEFENSE("Defense Pact"),
    TRADE("Trade Agreement"),
    ALLIANCE("Full Alliance"),
    OPEN_BORDERS("Open Borders");

    public final String label;
    TreatyType(String label) { this.label = label; }
}
