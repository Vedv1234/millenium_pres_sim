package com.millenium.presidentsim.domain.model;

public class HostedWorldEvent {
    public WorldEventType type;
    public int monthHosted;

    public HostedWorldEvent() {}
    public HostedWorldEvent(WorldEventType type, int monthHosted) {
        this.type = type;
        this.monthHosted = monthHosted;
    }
}
