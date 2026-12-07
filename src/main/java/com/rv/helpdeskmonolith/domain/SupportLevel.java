package com.rv.helpdeskmonolith.domain;

/** The support level a ticket is currently handled at. */
public enum SupportLevel {
    TIER1("Tier 1"),
    TIER2("Tier 2"),
    MANAGER("Manager");

    private final String label;

    SupportLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
