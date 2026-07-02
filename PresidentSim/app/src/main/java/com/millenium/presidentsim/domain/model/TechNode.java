package com.millenium.presidentsim.domain.model;

import java.util.ArrayList;
import java.util.List;

public class TechNode {
    public String id;
    public String name;
    public long cost;
    public int researchMonths;
    public List<String> prereqs = new ArrayList<>();
    public String description;

    public TechNode() {}
}
