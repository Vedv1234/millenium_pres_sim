package com.millenium.presidentsim.domain.model;

public enum NationalBrand {
    TECH_HUB("Tech Hub", "+$500K GDP/mo, +2 education/mo, cyber defense +1 effective level"),
    AGRI_POWER("Agricultural Power", "+5 food security/mo, -pollution 2/mo, +$300K GDP/mo"),
    MILITARY_FORTRESS("Military Fortress", "+20 military/yr, +1 coup tolerance, parade cooldown halved"),
    CULTURAL_CAPITAL("Cultural Capital", "+3 cultural influence/mo, +tourism 50%, +$200K GDP/mo");

    public final String label;
    public final String description;

    NationalBrand(String label, String description) {
        this.label = label;
        this.description = description;
    }
}
