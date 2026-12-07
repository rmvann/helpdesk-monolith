package com.rv.helpdeskmonolith.service.sorting;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TicketSorterTest {

    private final TicketSorter sorter = new TicketSorter(List.of(
            new OldestFirstSort(), new NewestFirstSort(), new AwaitingAgentFirstSort(), new CriticalOnlySort()),
            "oldest");

    private final User alice = TestData.customer("Alice");
    private final User dan = TestData.tier1("Dan");
    private final User maria = TestData.manager("Maria");

    private final Ticket old = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW.minusDays(2));
    private final Ticket middle = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW.minusDays(1));
    private final Ticket recent = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW);

    @Test
    void oldestAndNewestSortByCreationTime() {
        List<Ticket> tickets = List.of(middle, recent, old);

        assertThat(sorter.sort(tickets, "oldest", dan)).containsExactly(old, middle, recent);
        assertThat(sorter.sort(tickets, "newest", dan)).containsExactly(recent, middle, old);
    }

    @Test
    void awaitingAgentFirstPutsTicketsWaitingOnAgentFirst() {
        old.agentCommented(dan); // now awaiting the customer

        assertThat(sorter.sort(List.of(old, middle, recent), "awaiting-agent", dan))
                .containsExactly(middle, recent, old);
    }

    @Test
    void unknownKeyFallsBackToDefault() {
        assertThat(sorter.resolve("nonsense", dan).key()).isEqualTo("oldest");
        assertThat(sorter.resolve(null, dan).key()).isEqualTo("oldest");
    }

    @Test
    void criticalOnlyIsOfferedToManagersOnly() {
        assertThat(sorter.strategiesFor(dan)).extracting(TicketSortStrategy::key)
                .containsExactly("oldest", "newest", "awaiting-agent");
        assertThat(sorter.strategiesFor(maria)).extracting(TicketSortStrategy::key)
                .containsExactly("oldest", "newest", "awaiting-agent", "critical");
        assertThat(sorter.resolve("critical", dan).key()).isEqualTo("oldest");
    }

    @Test
    void criticalOnlyKeepsManagerLevelTickets() {
        Ticket critical = TestData.ticketAt(alice, Category.BILLING, SupportLevel.MANAGER, Department.BILLING);

        assertThat(sorter.sort(List.of(old, critical, recent), "critical", maria)).containsExactly(critical);
    }
}
