package com.rv.helpdeskmonolith.service;

/** Thrown when something does not exist, or the acting user is not allowed to see it. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
