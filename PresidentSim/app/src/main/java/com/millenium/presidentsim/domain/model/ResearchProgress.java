package com.millenium.presidentsim.domain.model;

public class ResearchProgress {
    public String techId;
    public int finishOnMonth;

    public ResearchProgress() {}
    public ResearchProgress(String techId, int finishOnMonth) {
        this.techId = techId;
        this.finishOnMonth = finishOnMonth;
    }
}
