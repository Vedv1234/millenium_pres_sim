package com.millenium.presidentsim.domain.model;

public enum HolidayType {
    INDEPENDENCE_DAY("Independence Day", "Celebrates national sovereignty."),
    VICTORY_DAY    ("Victory Day",       "Honors military victories."),
    UNITY_DAY      ("Unity Day",         "Celebrates multiculturalism."),
    FOUNDERS_DAY   ("Founders' Day",     "Honors the founding generation."),
    SCIENCE_DAY    ("Science Day",       "Celebrates research achievements.");

    public final String label;
    public final String description;
    HolidayType(String label, String description) { this.label = label; this.description = description; }
}
