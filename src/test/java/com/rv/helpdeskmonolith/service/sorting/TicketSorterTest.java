package com.rv.helpdeskmonolith.service.sorting;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TicketSorterTest {

    private final TicketSorter sorter = new TicketSorter(List.of(
            new OldestFirstSort(), new NewestFirstSort(), new AwaitingAgentFirstSort()), "oldest");

    private final User alice = TestData.customer("Alice");
    private final User dan = TestData.tier1("Dan");

    private final Ticket old = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW.minusDays(2));
    private final Ticket middle = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW.minusDays(1));
    private final Ticket recent = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW);

    @Test
    void oldestAndNewestSortByCreationTime() {
        List<Ticket> tickets = List.of(middle, recent, old);

        assertThat(sorter.sort(tickets, "oldest", TicketListType.ASSIGNED)).containsExactly(old, middle, recent);
        assertThat(sorter.sort(tickets, "newest", TicketListType.ACTIVE)).containsExactly(recent, middle, old);
    }

    @Test
    void awaitingAgentFirstPutsTicketsWaitingOnAgentFirst() {
        old.agentCommented(dan); // now awaiting the customer

        assertThat(sorter.sort(List.of(old, middle, recent), "awaiting-agent", TicketListType.ASSIGNED))
                .containsExactly(middle, recent, old);
    }

    @Test
    void unknownKeyFallsBackToDefault() {
        assertThat(sorter.resolve("nonsense", TicketListType.ASSIGNED).key()).isEqualTo("oldest");
        assertThat(sorter.resolve(null, TicketListType.ASSIGNED).key()).isEqualTo("oldest");
    }

    @Test
    void assignedAndAllListsOfferEveryStrategy() {
        assertThat(sorter.strategiesFor(TicketListType.ASSIGNED)).extracting(TicketSortStrategy::key)
                .containsExactly("oldest", "newest", "awaiting-agent");
        assertThat(sorter.strategiesFor(TicketListType.ALL)).extracting(TicketSortStrategy::key)
                .containsExactly("oldest", "newest", "awaiting-agent");
    }

    @Test
    void awaitingMyReplyIsNotOfferedForActiveList() {
        assertThat(sorter.strategiesFor(TicketListType.ACTIVE)).extracting(TicketSortStrategy::key)
                .containsExactly("oldest", "newest");
        assertThat(sorter.resolve("awaiting-agent", TicketListType.ACTIVE).key()).isEqualTo("oldest");
    }
}
