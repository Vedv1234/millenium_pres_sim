package com.millenium.presidentsim.domain.model;

public enum AnthemTheme {
    PATRIOTIC    ("Patriotic",     "military",      "Stirring march — Military faction +3."),
    PEACEFUL     ("Peaceful",      "workers",       "Harmonious melody — Workers faction +3."),
    REVOLUTIONARY("Revolutionary", "intellectuals", "Bold anthem — Intellectuals faction +3."),
    FUTURISTIC   ("Futuristic",    "business",      "Synth-forward — Business faction +3.");

    public final String label;
    public final String factionBoosted;
    public final String description;

    AnthemTheme(String label, String factionBoosted, String description) {
        this.label = label;
        this.factionBoosted = factionBoosted;
        this.description = description;
    }
}
