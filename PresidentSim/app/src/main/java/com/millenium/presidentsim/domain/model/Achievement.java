package com.millenium.presidentsim.domain.model;

public class Achievement {
    public AchievementId id;
    public int unlockedMonth;

    public Achievement() {}
    public Achievement(AchievementId id, int unlockedMonth) {
        this.id = id;
        this.unlockedMonth = unlockedMonth;
    }
}
