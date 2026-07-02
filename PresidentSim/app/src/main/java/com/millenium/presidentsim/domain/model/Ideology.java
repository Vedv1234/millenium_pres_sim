package com.millenium.presidentsim.domain.model;

/** Government type chosen at start. Each ideology nudges the simulation. */
public enum Ideology {
    DEMOCRACY    ("Democracy",    "Scandals hit harder, but treaties are easier and approval drifts +1/mo at low approval.",
                  /*scandalMult*/ 1.5, /*treatyRelax*/ 5,  /*approvalDriftBoost*/ 1, /*aiRelationBase*/ +5),
    AUTOCRACY    ("Autocracy",    "Protests cost less approval, propaganda is 25% cheaper, AI baseline relations -10.",
                  1.0, 0, 0, -10),
    THEOCRACY    ("Theocracy",    "Religious bloc loyal; approval steadier but research is 25% slower.",
                  0.8, 0, 0, 0),
    SOCIALISM    ("Socialism",    "Hospital/Garden/University GDP +25%; tax revenue -10%.",
                  1.0, 0, 0, +3),
    TECHNOCRACY  ("Technocracy",  "Research 30% faster, scandals -25%, but elections need +5 more approval.",
                  0.75, 0, 0, 0);

    public final String label;
    public final String description;
    public final double scandalMultiplier;
    public final int treatyThresholdRelax;
    public final int approvalDriftBoostAtLow;
    public final int aiRelationBaseShift;

    Ideology(String label, String description, double scandalMultiplier,
             int treatyThresholdRelax, int approvalDriftBoostAtLow, int aiRelationBaseShift) {
        this.label = label;
        this.description = description;
        this.scandalMultiplier = scandalMultiplier;
        this.treatyThresholdRelax = treatyThresholdRelax;
        this.approvalDriftBoostAtLow = approvalDriftBoostAtLow;
        this.aiRelationBaseShift = aiRelationBaseShift;
    }
}
