package com.rv.helpdeskmonolith.web;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WebExceptionHandlerTest {

    @Test
    void ticketActionsGoBackToTheTicketPage() {
        assertThat(WebExceptionHandler.pageFor("/tickets/42/close")).isEqualTo("/tickets/42");
        assertThat(WebExceptionHandler.pageFor("/tickets/42")).isEqualTo("/tickets/42");
    }

    @Test
    void otherPagesGoHome() {
        assertThat(WebExceptionHandler.pageFor("/tickets")).isEqualTo("/");
        assertThat(WebExceptionHandler.pageFor("/notifications/3/open")).isEqualTo("/");
    }
}
