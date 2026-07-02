package com.millenium.presidentsim.domain.model;

public class ProxyWar {
    public String targetId;
    public int startedMonth;

    public ProxyWar() {}
    public ProxyWar(String targetId, int startedMonth) {
        this.targetId = targetId;
        this.startedMonth = startedMonth;
    }
}
