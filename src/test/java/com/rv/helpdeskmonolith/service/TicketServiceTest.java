package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.TicketRepository;
import com.rv.helpdeskmonolith.service.escalation.EscalationChainConfig;
import com.rv.helpdeskmonolith.service.sorting.AwaitingAgentFirstSort;
import com.rv.helpdeskmonolith.service.sorting.NewestFirstSort;
import com.rv.helpdeskmonolith.service.sorting.OldestFirstSort;
import com.rv.helpdeskmonolith.service.sorting.TicketListType;
import com.rv.helpdeskmonolith.service.sorting.TicketSortStrategy;
import com.rv.helpdeskmonolith.service.sorting.TicketSorter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    private TicketService ticketService;

    private final User alice = TestData.customer("Alice");
    private final User bob = TestData.customer("Bob");
    private final User dan = TestData.tier1("Dan");
    private final User eve = TestData.tier1("Eve");
    private final User frank = TestData.tier2("Frank", Department.BILLING);
    private final User grace = TestData.tier2("Grace", Department.TECHNICAL);
    private final User maria = TestData.manager("Maria");

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TestData.NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        TicketSorter sorter = new TicketSorter(List.of(new OldestFirstSort(), new NewestFirstSort(),
                new AwaitingAgentFirstSort()), "oldest");
        ticketService = new TicketService(ticketRepository, new TicketFactory(clock),
                new EscalationChainConfig().escalationChain(), sorter);
        lenient().when(ticketRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Ticket stored(Ticket ticket) {
        when(ticketRepository.findById(ticket.getId())).thenReturn(Optional.of(ticket));
        return ticket;
    }

    @Nested
    class CreateTicket {

        @Test
        void customerCreatesTicketAwaitingAgentAtTier1() {
            Ticket ticket = ticketService.createTicket(alice, "Can't log in", Category.ACCOUNT, "Help");

            assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
            assertThat(ticket.getLevel()).isEqualTo(SupportLevel.TIER1);
            assertThat(ticket.getCustomer()).isEqualTo(alice);
            verify(ticketRepository).save(ticket);
        }

        @Test
        void emptyTitleOrDescriptionIsRejected() {
            assertThatThrownBy(() -> ticketService.createTicket(alice, " ", Category.ACCOUNT, "Help"))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("Title is required.");
            assertThatThrownBy(() -> ticketService.createTicket(alice, "T", Category.ACCOUNT, ""))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("Description is required.");
            assertThatThrownBy(() -> ticketService.createTicket(alice, "T", null, "D"))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("Category is required.");
            verify(ticketRepository, never()).save(any());
        }

        @Test
        void agentCannotCreateTicket() {
            assertThatThrownBy(() -> ticketService.createTicket(dan, "T", Category.ACCOUNT, "D"))
                    .isInstanceOf(BusinessRuleException.class);
        }
    }

    @Nested
    class ViewTickets {

        @Test
        void eachRoleSeesOnlyTicketsAtTheirLevelAndDepartment() {
            Ticket tier1 = TestData.ticket(alice, Category.BILLING);
            Ticket tier2Billing = TestData.ticketAt(alice, Category.TECHNICAL, SupportLevel.TIER2, Department.BILLING);
            Ticket manager = TestData.ticketAt(alice, Category.ACCOUNT, SupportLevel.MANAGER, Department.ACCOUNT);

            assertThat(ticketService.canView(alice, tier1)).isTrue();
            assertThat(ticketService.canView(bob, tier1)).isFalse();

            assertThat(ticketService.canView(dan, tier1)).isTrue();
            assertThat(ticketService.canView(dan, tier2Billing)).isFalse();

            // department saved on the ticket counts, not the current category
            assertThat(ticketService.canView(frank, tier2Billing)).isTrue();
            assertThat(ticketService.canView(grace, tier2Billing)).isFalse();
            assertThat(ticketService.canView(frank, tier1)).isFalse();

            assertThat(ticketService.canView(maria, tier1)).isTrue();
            assertThat(ticketService.canView(maria, tier2Billing)).isTrue();
            assertThat(ticketService.canView(maria, manager)).isTrue();
        }

        @Test
        void getTicketForUserReturnsVisibleTicket() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));

            assertThat(ticketService.getTicketForUser(ticket.getId(), alice)).isSameAs(ticket);
        }

        @Test
        void getTicketForUserHidesOtherCustomersAndOtherLevels() {
            Ticket ticket = stored(TestData.ticketAt(alice, Category.BILLING, SupportLevel.TIER2, Department.BILLING));

            assertThatThrownBy(() -> ticketService.getTicketForUser(ticket.getId(), bob))
                    .isInstanceOf(NotFoundException.class);
            assertThatThrownBy(() -> ticketService.getTicketForUser(ticket.getId(), dan))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        void getTicketForUserFailsForUnknownTicket() {
            when(ticketRepository.findById(404L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> ticketService.getTicketForUser(404L, maria))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        void customerSeesActiveTickets() {
            Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
            when(ticketRepository.findByCustomerAndStatusNotOrderByCreatedAtDesc(alice, TicketStatus.CLOSED))
                    .thenReturn(List.of(ticket));

            assertThat(ticketService.activeTicketsForCustomer(alice)).containsExactly(ticket);
        }

        @Test
        void agentCannotUseCustomerList() {
            assertThatThrownBy(() -> ticketService.activeTicketsForCustomer(dan))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void tier1ActiveListUsesLevel() {
            Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
            when(ticketRepository.findByLevelAndAssignedAgentIsNullAndStatusNotOrderByCreatedAtAsc(
                    SupportLevel.TIER1, TicketStatus.CLOSED)).thenReturn(List.of(ticket));

            assertThat(ticketService.activeTicketsForAgent(dan, null)).containsExactly(ticket);
        }

        @Test
        void tier2ActiveListUsesSavedDepartment() {
            Ticket ticket = TestData.ticketAt(alice, Category.BILLING, SupportLevel.TIER2, Department.BILLING);
            when(ticketRepository.findByLevelAndDepartmentAndAssignedAgentIsNullAndStatusNotOrderByCreatedAtAsc(
                    SupportLevel.TIER2, Department.BILLING, TicketStatus.CLOSED)).thenReturn(List.of(ticket));

            assertThat(ticketService.activeTicketsForAgent(frank, null)).containsExactly(ticket);
        }

        @Test
        void activeListIsSortedByChosenRule() {
            Ticket older = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW.minusDays(1));
            Ticket newer = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW);
            when(ticketRepository.findByLevelAndAssignedAgentIsNullAndStatusNotOrderByCreatedAtAsc(
                    SupportLevel.TIER1, TicketStatus.CLOSED)).thenReturn(List.of(older, newer));

            assertThat(ticketService.activeTicketsForAgent(dan, "newest")).containsExactly(newer, older);
            assertThat(ticketService.activeTicketsForAgent(dan, "unknown")).containsExactly(older, newer);
            // "Awaiting my reply first" isn't offered for the active list, so the default is used
            assertThat(ticketService.activeTicketsForAgent(dan, "awaiting-agent")).containsExactly(older, newer);
        }

        @Test
        void customerCannotUseAgentList() {
            assertThatThrownBy(() -> ticketService.activeTicketsForAgent(alice, "oldest"))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void assignedTicketsAreSortedByChosenRule() {
            Ticket older = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW.minusDays(1));
            Ticket newer = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW);
            when(ticketRepository.findByAssignedAgentAndStatusNot(dan, TicketStatus.CLOSED))
                    .thenReturn(List.of(older, newer));

            assertThat(ticketService.assignedTicketsForAgent(dan, "newest")).containsExactly(newer, older);
            assertThat(ticketService.assignedTicketsForAgent(dan, null)).containsExactly(older, newer);
        }

        @Test
        void customerHasNoAssignedTickets() {
            assertThatThrownBy(() -> ticketService.assignedTicketsForAgent(alice, "oldest"))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void managerSeesAllTicketsSorted() {
            Ticket older = TestData.ticket(alice, Category.ACCOUNT, TestData.NOW.minusDays(1));
            Ticket newer = TestData.ticketAt(alice, Category.ACCOUNT, SupportLevel.MANAGER, Department.ACCOUNT);
            when(ticketRepository.findAllByOrderByCreatedAtAsc()).thenReturn(List.of(older, newer));

            assertThat(ticketService.allTicketsForManager(maria, "oldest")).containsExactly(older, newer);
            assertThat(ticketService.allTicketsForManager(maria, "newest")).containsExactly(newer, older);
        }

        @Test
        void onlyManagerSeesAllTickets() {
            assertThatThrownBy(() -> ticketService.allTicketsForManager(frank, "oldest"))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void sortOptionsDependOnRoleAndList() {
            assertThat(ticketService.sortOptionsFor(dan, TicketListType.ASSIGNED)).extracting(TicketSortStrategy::key)
                    .containsExactly("oldest", "newest", "awaiting-agent");
            assertThat(ticketService.sortOptionsFor(dan, TicketListType.ACTIVE)).extracting(TicketSortStrategy::key)
                    .containsExactly("oldest", "newest");
            assertThat(ticketService.sortOptionsFor(maria, TicketListType.ALL)).extracting(TicketSortStrategy::key)
                    .containsExactly("oldest", "newest", "awaiting-agent");
        }

        @Test
        void customerHasNoSortOptions() {
            assertThatThrownBy(() -> ticketService.sortOptionsFor(alice, TicketListType.ASSIGNED))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void selectedSortKeyUsesAllowedKey() {
            assertThat(ticketService.selectedSortKey("newest", dan, TicketListType.ACTIVE)).isEqualTo("newest");
            assertThat(ticketService.selectedSortKey("awaiting-agent", dan, TicketListType.ASSIGNED))
                    .isEqualTo("awaiting-agent");
        }

        @Test
        void selectedSortKeyFallsBackToDefaultWhenNotAllowed() {
            assertThat(ticketService.selectedSortKey("nonsense", dan, TicketListType.ASSIGNED)).isEqualTo("oldest");
            assertThat(ticketService.selectedSortKey("awaiting-agent", dan, TicketListType.ACTIVE)).isEqualTo("oldest");
            assertThatThrownBy(() -> ticketService.selectedSortKey("oldest", alice, TicketListType.ACTIVE))
                    .isInstanceOf(BusinessRuleException.class);
        }
    }

    @Nested
    class Actions {

        @Test
        void ownerCustomerMayCommentAndCancel() {
            TicketActions actions = ticketService.actionsFor(TestData.ticket(alice, Category.ACCOUNT), alice);

            assertThat(actions.canComment()).isTrue();
            assertThat(actions.canCancel()).isTrue();
            assertThat(actions.canClose()).isFalse();
            assertThat(actions.canEscalate()).isFalse();
        }

        @Test
        void assignedAgentMayDoEverythingButCancel() {
            Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
            ticket.assignTo(dan);

            TicketActions actions = ticketService.actionsFor(ticket, dan);

            assertThat(actions).isEqualTo(new TicketActions(true, false, true, true, true, true));
        }

        @Test
        void otherAgentAndClosedTicketAllowNothing() {
            Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
            ticket.assignTo(dan);
            assertThat(ticketService.actionsFor(ticket, eve))
                    .isEqualTo(new TicketActions(false, false, false, false, false, false));

            ticket.close();
            assertThat(ticketService.actionsFor(ticket, dan))
                    .isEqualTo(new TicketActions(false, false, false, false, false, false));
        }

        @Test
        void managerCannotEscalateOrChangeCategory() {
            Ticket ticket = TestData.ticketAt(alice, Category.ACCOUNT, SupportLevel.MANAGER, Department.ACCOUNT);

            TicketActions actions = ticketService.actionsFor(ticket, maria);

            assertThat(actions.canComment()).isTrue();
            assertThat(actions.canEscalate()).isFalse();
            assertThat(actions.canChangeCategory()).isFalse();
        }

        @Test
        void checkAgentCanWorkOnAcceptsOwnQueue() {
            Ticket ticket = TestData.ticketAt(alice, Category.TECHNICAL, SupportLevel.TIER2, Department.BILLING);

            ticketService.checkAgentCanWorkOn(ticket, frank); // no exception
        }

        @Test
        void checkAgentCanWorkOnRejectsOtherQueuesAndOtherAgentsTickets() {
            Ticket tier2 = TestData.ticketAt(alice, Category.TECHNICAL, SupportLevel.TIER2, Department.BILLING);
            Ticket dansTicket = TestData.ticket(alice, Category.ACCOUNT);
            dansTicket.assignTo(dan);

            assertThatThrownBy(() -> ticketService.checkAgentCanWorkOn(tier2, grace))
                    .isInstanceOf(BusinessRuleException.class);
            assertThatThrownBy(() -> ticketService.checkAgentCanWorkOn(tier2, maria))
                    .isInstanceOf(BusinessRuleException.class);
            assertThatThrownBy(() -> ticketService.checkAgentCanWorkOn(dansTicket, eve))
                    .isInstanceOf(BusinessRuleException.class);
            assertThatThrownBy(() -> ticketService.checkAgentCanWorkOn(dansTicket, alice))
                    .isInstanceOf(BusinessRuleException.class);
        }
    }

    @Nested
    class Unassign {

        @Test
        void assignedAgentUnassigns() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));
            ticket.agentCommented(dan);

            ticketService.unassign(ticket.getId(), dan);

            assertThat(ticket.getAssignedAgent()).isNull();
            assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_CUSTOMER);
        }

        @Test
        void otherAgentCannotUnassign() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));
            ticket.assignTo(dan);

            assertThatThrownBy(() -> ticketService.unassign(ticket.getId(), eve))
                    .isInstanceOf(BusinessRuleException.class);
            assertThat(ticket.getAssignedAgent()).isEqualTo(dan);
        }
    }

    @Nested
    class EscalateAndChangeCategory {

        @Test
        void tier1EscalatesToMatchingDepartment() {
            Ticket ticket = stored(TestData.ticket(alice, Category.BILLING));
            ticket.assignTo(dan);

            ticketService.escalate(ticket.getId(), dan);

            assertThat(ticket.getLevel()).isEqualTo(SupportLevel.TIER2);
            assertThat(ticket.getDepartment()).isEqualTo(Department.BILLING);
            assertThat(ticket.getAssignedAgent()).isNull();
        }

        @Test
        void managerCannotEscalate() {
            Ticket ticket = stored(TestData.ticketAt(alice, Category.ACCOUNT, SupportLevel.MANAGER, Department.ACCOUNT));

            assertThatThrownBy(() -> ticketService.escalate(ticket.getId(), maria))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessage("Ticket is already at the highest level.");
        }

        @Test
        void tier1ChangesCategoryBeforeEscalating() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));

            ticketService.changeCategory(ticket.getId(), dan, Category.TECHNICAL);
            ticketService.escalate(ticket.getId(), dan);

            assertThat(ticket.getDepartment()).isEqualTo(Department.TECHNICAL);
        }

        @Test
        void tier2CategoryChangeKeepsSavedDepartment() {
            Ticket ticket = stored(TestData.ticketAt(alice, Category.BILLING, SupportLevel.TIER2, Department.BILLING));

            ticketService.changeCategory(ticket.getId(), frank, Category.TECHNICAL);

            assertThat(ticket.getCategory()).isEqualTo(Category.TECHNICAL);
            assertThat(ticket.getDepartment()).isEqualTo(Department.BILLING);
            assertThat(ticketService.canView(frank, ticket)).isTrue();
        }

        @Test
        void managerAndCustomerCannotChangeCategory() {
            assertThatThrownBy(() -> ticketService.changeCategory(1L, maria, Category.BILLING))
                    .isInstanceOf(BusinessRuleException.class);
            assertThatThrownBy(() -> ticketService.changeCategory(1L, alice, Category.BILLING))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void changeCategoryNeedsCategory() {
            assertThatThrownBy(() -> ticketService.changeCategory(1L, dan, null))
                    .isInstanceOf(BusinessRuleException.class);
        }
    }

    @Nested
    class CloseAndCancel {

        @Test
        void assignedAgentClosesTicket() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));
            ticket.assignTo(dan);

            ticketService.close(ticket.getId(), dan);

            assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
        }

        @Test
        void unassignedTicketCannotBeClosed() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));

            assertThatThrownBy(() -> ticketService.close(ticket.getId(), dan))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void customerCancelsOwnTicket() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));

            ticketService.cancel(ticket.getId(), alice);

            assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
        }

        @Test
        void closedTicketCannotBeCancelledAgain() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));
            ticket.cancel();

            assertThatThrownBy(() -> ticketService.cancel(ticket.getId(), alice))
                    .isInstanceOf(BusinessRuleException.class);
        }

        @Test
        void otherCustomerCannotCancel() {
            Ticket ticket = stored(TestData.ticket(alice, Category.ACCOUNT));

            assertThatThrownBy(() -> ticketService.cancel(ticket.getId(), bob))
                    .isInstanceOf(NotFoundException.class);
            assertThatThrownBy(() -> ticketService.cancel(ticket.getId(), dan))
                    .isInstanceOf(BusinessRuleException.class);
        }
    }
}
