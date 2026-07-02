package com.millenium.presidentsim.domain.model;

public enum StateReligion {
    NONE("No Declaration", "No official stance on religion."),
    OFFICIAL("State Religion", "+cultural influence, theocratic relations, but secular nations disapprove."),
    SECULAR("Secular State", "+civil liberties, democratic relations, but theocratic nations disapprove.");

    public final String label;
    public final String description;

    StateReligion(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
