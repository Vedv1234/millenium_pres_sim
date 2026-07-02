package com.millenium.presidentsim.domain.model;

public enum SummitTopic {
    CLIMATE("Climate Accord"),
    NUCLEAR_DISARM("Nuclear Disarmament"),
    TRADE_BLOC("Global Trade Bloc"),
    HUMAN_RIGHTS("Human Rights Charter"),
    SPACE_TREATY("Outer Space Treaty");

    public final String label;
    SummitTopic(String label) { this.label = label; }
}
