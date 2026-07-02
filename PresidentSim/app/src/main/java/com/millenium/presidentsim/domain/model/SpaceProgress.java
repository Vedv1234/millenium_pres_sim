package com.millenium.presidentsim.domain.model;

public class SpaceProgress {
    public SpaceMilestone milestone;
    public int finishOnMonth;

    public SpaceProgress() {}
    public SpaceProgress(SpaceMilestone milestone, int finishOnMonth) {
        this.milestone = milestone;
        this.finishOnMonth = finishOnMonth;
    }
}
