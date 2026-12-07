package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class TicketFactoryTest {

    private final Clock clock = Clock.fixed(TestData.NOW.atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());
    private final TicketFactory factory = new TicketFactory(clock);

    @Test
    void newTicketStartsAwaitingAgentAtTier1() {
        User alice = TestData.customer("Alice");

        Ticket ticket = factory.create(alice, "  Can't log in ", Category.ACCOUNT, " Help ");

        assertThat(ticket.getCustomer()).isEqualTo(alice);
        assertThat(ticket.getTitle()).isEqualTo("Can't log in");
        assertThat(ticket.getDescription()).isEqualTo("Help");
        assertThat(ticket.getCategory()).isEqualTo(Category.ACCOUNT);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
        assertThat(ticket.getLevel()).isEqualTo(SupportLevel.TIER1);
        assertThat(ticket.getAssignedAgent()).isNull();
        assertThat(ticket.getDepartment()).isNull();
        assertThat(ticket.getCreatedAt()).isEqualTo(TestData.NOW);
    }

    @Test
    void createAtUsesGivenTime() {
        Ticket ticket = factory.createAt(TestData.customer("Bob"), "T", Category.BILLING, "D",
                TestData.NOW.minusDays(3));

        assertThat(ticket.getCreatedAt()).isEqualTo(TestData.NOW.minusDays(3));
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
    }
}
