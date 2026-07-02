package com.millenium.presidentsim.domain.model;

public enum ConstitutionalReform {
    EXTEND_TERM("Extend Term", "+48 months to maximum game length."),
    ABOLISH_ELECTIONS("Abolish Elections", "No more election loss risk. -10 civil liberties."),
    BILL_OF_RIGHTS("Bill of Rights", "+25 civil liberties permanently. +5 legacy.");

    public final String label;
    public final String description;

    ConstitutionalReform(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
