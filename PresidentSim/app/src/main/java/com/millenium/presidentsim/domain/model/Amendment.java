package com.millenium.presidentsim.domain.model;

public enum Amendment {
    ABOLISH_TERM_LIMITS("Abolish Term Limits",
        "Elections still occur but you can't lose from term-limit game-over. -5 global relations.",
        0, -5),
    FREE_HEALTHCARE("Free Healthcare Act",
        "Healthcare rating +30 instantly, hospitals upkeep halved. Treasury -$3M/mo ongoing.",
        +4, 0),
    MANDATORY_EDUCATION("Mandatory Education",
        "Education index +20 instantly, research 10% faster. Approval -5 (unpopular mandate).",
        -5, 0),
    MILITARY_DRAFT("Military Draft Law",
        "Military +200 one-time. Approval -8. Cannot be undone.",
        -8, 0),
    FREEDOM_OF_PRESS("Freedom of Press",
        "Civil liberties +20, corruption -10, scandal damage halved. State media forced OFF.",
        +3, +5);

    public final String title;
    public final String description;
    public final int approvalDelta;
    public final int relationDeltaAll;

    Amendment(String title, String description, int approvalDelta, int relationDeltaAll) {
        this.title = title;
        this.description = description;
        this.approvalDelta = approvalDelta;
        this.relationDeltaAll = relationDeltaAll;
    }
}
