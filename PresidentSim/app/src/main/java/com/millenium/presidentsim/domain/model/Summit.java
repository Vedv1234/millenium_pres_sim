package com.millenium.presidentsim.domain.model;

import java.util.ArrayList;
import java.util.List;

public class Summit {
    public String id;
    public SummitTopic topic;
    public String hostId;
    public int monthHeld;
    public List<String> attendees = new ArrayList<>();
    public boolean resolved;
    public Boolean playerVote;   // null = not yet voted
    public Boolean passed;       // null until resolved

    public Summit() {}
}
