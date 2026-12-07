package com.rv.helpdeskmonolith.domain;

/** Thrown when an action breaks a help desk rule, for example commenting on a closed ticket. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
