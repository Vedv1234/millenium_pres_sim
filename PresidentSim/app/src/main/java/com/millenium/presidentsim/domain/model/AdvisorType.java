package com.millenium.presidentsim.domain.model;

/** A cabinet minister you can hire. Salary is deducted monthly. */
public enum AdvisorType {
    FINANCE  ("Finance Minister",  150_000L,
              "+10% monthly tax revenue and -10% building upkeep."),
    DEFENSE  ("Defense Minister",  180_000L,
              "+15 base military each month, war score boost in skirmishes."),
    SCIENCE  ("Science Minister",  140_000L,
              "Research finishes 20% faster (rounded down)."),
    INTERIOR ("Interior Minister", 120_000L,
              "Approval drifts +1 each month while in cabinet."),
    FOREIGN  ("Foreign Minister",  130_000L,
              "Treaty refusal threshold relaxed by 10."),
    SPYMASTER("Spymaster",         170_000L,
              "+20% espionage success and halves caught-chance.");

    public final String displayName;
    public final long monthlySalary;
    public final String description;

    AdvisorType(String displayName, long salary, String description) {
        this.displayName = displayName;
        this.monthlySalary = salary;
        this.description = description;
    }
}
