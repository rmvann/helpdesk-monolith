package com.rv.helpdeskmonolith.domain;

/** The role of a user. Every role except CUSTOMER is a support agent working at one support level. */
public enum Role {
    CUSTOMER("Customer", null),
    TIER1("Tier 1 Agent", SupportLevel.TIER1),
    TIER2("Tier 2 Specialist", SupportLevel.TIER2),
    MANAGER("Manager", SupportLevel.MANAGER);

    private final String label;
    private final SupportLevel supportLevel;

    Role(String label, SupportLevel supportLevel) {
        this.label = label;
        this.supportLevel = supportLevel;
    }

    public String getLabel() {
        return label;
    }

    /** The ticket level this role works on, or null for customers. */
    public SupportLevel getSupportLevel() {
        return supportLevel;
    }

    public boolean isAgent() {
        return this != CUSTOMER;
    }
}
