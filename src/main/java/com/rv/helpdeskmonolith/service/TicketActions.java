package com.rv.helpdeskmonolith.service;

/** Which ticket buttons the acting user may use on a ticket page. */
public record TicketActions(
        boolean canComment,
        boolean canCancel,
        boolean canClose,
        boolean canUnassign,
        boolean canEscalate,
        boolean canChangeCategory) {
}
