package com.rv.helpdeskmonolith.web;

/** Thrown when a page needs an acting user but none has been chosen yet. */
public class NoActingUserException extends RuntimeException {

    public NoActingUserException() {
        super("Choose a user first.");
    }
}
