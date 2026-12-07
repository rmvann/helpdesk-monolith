package com.rv.helpdeskmonolith.domain.state;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketStateTest {

    private User alice;
    private User dan;
    private User eve;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        alice = TestData.customer("Alice");
        dan = TestData.tier1("Dan");
        eve = TestData.tier1("Eve");
        ticket = TestData.ticket(alice, Category.ACCOUNT);
    }

    @Test
    void eachStatusUsesOneSharedStateInstance() {
        assertThat(TicketStatus.AWAITING_AGENT.state()).isSameAs(AwaitingAgentState.INSTANCE);
        assertThat(TicketStatus.AWAITING_CUSTOMER.state()).isSameAs(AwaitingCustomerState.INSTANCE);
        assertThat(TicketStatus.CLOSED.state()).isSameAs(ClosedState.INSTANCE);
        assertThat(AwaitingAgentState.INSTANCE.status()).isEqualTo(TicketStatus.AWAITING_AGENT);
    }

    @Test
    void agentCommentClaimsUnassignedTicketAndWaitsForCustomer() {
        ticket.agentCommented(dan);

        assertThat(ticket.getAssignedAgent()).isEqualTo(dan);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_CUSTOMER);
    }

    @Test
    void agentCommentDoesNotReplaceExistingAgent() {
        ticket.assignTo(dan);

        ticket.agentCommented(eve);

        assertThat(ticket.getAssignedAgent()).isEqualTo(dan);
    }

    @Test
    void customerCommentReturnsTicketToAgent() {
        ticket.agentCommented(dan);

        ticket.customerCommented();

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
    }

    @Test
    void closeAndCancelCloseOpenTickets() {
        ticket.close();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
        assertThat(ticket.isOpen()).isFalse();

        Ticket other = TestData.ticket(alice, Category.BILLING);
        other.agentCommented(dan);
        other.cancel();
        assertThat(other.getStatus()).isEqualTo(TicketStatus.CLOSED);
    }

    @Test
    void escalateMovesTicketUnassignsAndWaitsForAgent() {
        ticket.agentCommented(dan);

        ticket.escalate(SupportLevel.TIER2, Department.ACCOUNT);

        assertThat(ticket.getLevel()).isEqualTo(SupportLevel.TIER2);
        assertThat(ticket.getDepartment()).isEqualTo(Department.ACCOUNT);
        assertThat(ticket.getAssignedAgent()).isNull();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
    }

    @Test
    void unassignAndChangeCategoryWorkOnOpenTickets() {
        ticket.assignTo(dan);

        ticket.unassign();
        ticket.changeCategory(Category.TECHNICAL);

        assertThat(ticket.getAssignedAgent()).isNull();
        assertThat(ticket.getCategory()).isEqualTo(Category.TECHNICAL);
    }

    @Test
    void closedTicketRejectsEveryAction() {
        ticket.close();

        assertThatThrownBy(() -> ticket.agentCommented(dan)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> ticket.customerCommented()).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> ticket.close()).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> ticket.cancel()).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> ticket.escalate(SupportLevel.TIER2, Department.ACCOUNT))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> ticket.changeCategory(Category.BILLING)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> ticket.unassign()).isInstanceOf(BusinessRuleException.class);
    }
}
