package com.rv.helpdeskmonolith.domain;

/** A Tier 2 department. Tier 2 specialists belong to one department. */
public enum Department {
    ACCOUNT("Account"),
    BILLING("Billing"),
    TECHNICAL("Technical");

    private final String label;

    Department(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
