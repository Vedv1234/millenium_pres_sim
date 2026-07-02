package com.millenium.presidentsim.domain.model;

import java.util.ArrayList;
import java.util.List;

public class GameEvent {
    public String id;
    public EventKind kind;
    public String title;
    public String body;
    public List<EventChoice> choices = new ArrayList<>();
    public int month;
    public boolean resolved;

    public GameEvent() {}
}
