package com.millenium.presidentsim.domain.model;

/**
 * Four domestic factions. Overall approval = weighted average.
 * Specific actions swing individual factions.
 */
public class FactionApproval {
    public int workers = 55;      // affected by: hospitals, gardens, conscription (-), welfare events
    public int business = 55;     // affected by: GDP growth, tax cuts, loans, airlines, tourism hubs
    public int military = 55;     // affected by: military bases, war declarations, conscription (+), peace (-)
    public int intellectuals = 55;// affected by: universities, research, civil liberties, propaganda (-)

    public FactionApproval() {}

    public int overall() {
        return (workers * 30 + business * 30 + military * 20 + intellectuals * 20) / 100;
    }
}
