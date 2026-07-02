package com.millenium.presidentsim.domain.model;

public class Election {
    public int month;            // month when election was held
    public int approvalAtVote;   // approval % at the moment of vote
    public boolean won;          // true = re-elected, false = lost office

    public Election() {}
    public Election(int month, int approvalAtVote, boolean won) {
        this.month = month;
        this.approvalAtVote = approvalAtVote;
        this.won = won;
    }
}
