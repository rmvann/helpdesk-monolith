package com.rv.helpdeskmonolith.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

/** A sample user: a customer or a support agent. Department is only set for Tier 2 specialists. */
@Entity
@Table(name = "app_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    private Department department;

    protected User() {
        // for JPA
    }

    public User(String name, Role role, Department department) {
        this.name = name;
        this.role = role;
        this.department = department;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Role getRole() {
        return role;
    }

    public Department getDepartment() {
        return department;
    }

    public boolean isAgent() {
        return role.isAgent();
    }

    public boolean isCustomer() {
        return role == Role.CUSTOMER;
    }

    public boolean isManager() {
        return role == Role.MANAGER;
    }

    /** Name plus role, e.g. "Frank (Tier 2 Specialist, Billing)". */
    public String getDisplayName() {
        String text = name + " (" + role.getLabel();
        if (department != null) {
            text += ", " + department.getLabel();
        }
        return text + ")";
    }

    public boolean sameAs(User other) {
        return other != null && id != null && id.equals(other.getId());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
