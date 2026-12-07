package com.rv.helpdeskmonolith.domain;

/** The kind of problem a ticket is about. The category decides which Tier 2 department receives an escalated ticket. */
public enum Category {
    ACCOUNT("Account", Department.ACCOUNT),
    BILLING("Billing", Department.BILLING),
    TECHNICAL("Technical", Department.TECHNICAL);

    private final String label;
    private final Department department;

    Category(String label, Department department) {
        this.label = label;
        this.department = department;
    }

    public String getLabel() {
        return label;
    }

    public Department getDepartment() {
        return department;
    }
}
