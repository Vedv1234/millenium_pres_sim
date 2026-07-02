package com.millenium.presidentsim.domain.model;

public enum AchievementId {
    FIRST_BUILD            ("First Brick",            "Complete your first construction."),
    BILLIONAIRE            ("Billion Dollar Budget",  "Hold $1B in the treasury."),
    BELOVED                ("Beloved Leader",         "Reach 90% approval."),
    PACIFIST_DECADE        ("Decade of Peace",        "10 in-game years with zero declared wars."),
    CONQUEROR              ("Conqueror",              "Win a war."),
    DIPLOMAT               ("Diplomat",               "Sign 5 treaties."),
    SCIENTIST              ("Pioneer",                "Research 5 technologies."),
    SPYMASTER              ("Spymaster",              "Run 3 successful espionage operations."),
    SUMMIT_HOST            ("Summit Host",            "Host 3 summits."),
    SURVIVOR               ("Two-Term President",     "Win re-election once.");

    public final String title;
    public final String description;
    AchievementId(String title, String description) {
        this.title = title;
        this.description = description;
    }
}
