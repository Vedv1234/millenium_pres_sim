package com.millenium.presidentsim.domain.model;

public class MilitaryBranches {
    public int army;
    public int navy;
    public int airForce;

    public MilitaryBranches() {}

    public int combined() { return army + navy + airForce; }
}
