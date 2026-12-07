package com.rv.helpdeskmonolith.service.escalation;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EscalationChainTest {

    private final EscalationHandler chain = new EscalationChainConfig().escalationChain();
    private final User alice = TestData.customer("Alice");
    private final User dan = TestData.tier1("Dan");

    @Test
    void tier1GoesToTier2DepartmentMatchingCategory() {
        Ticket ticket = TestData.ticket(alice, Category.BILLING);
        ticket.agentCommented(dan);

        chain.escalate(ticket);

        assertThat(ticket.getLevel()).isEqualTo(SupportLevel.TIER2);
        assertThat(ticket.getDepartment()).isEqualTo(Department.BILLING);
        assertThat(ticket.getAssignedAgent()).isNull();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
    }

    @Test
    void tier2GoesToManagerAndKeepsDepartment() {
        Ticket ticket = TestData.ticketAt(alice, Category.TECHNICAL, SupportLevel.TIER2, Department.BILLING);

        chain.escalate(ticket);

        assertThat(ticket.getLevel()).isEqualTo(SupportLevel.MANAGER);
        assertThat(ticket.getDepartment()).isEqualTo(Department.BILLING);
    }

    @Test
    void managerLevelIsRejected() {
        Ticket ticket = TestData.ticketAt(alice, Category.ACCOUNT, SupportLevel.MANAGER, Department.ACCOUNT);

        assertThatThrownBy(() -> chain.escalate(ticket))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Ticket is already at the highest level.");
    }

    @Test
    void closedTicketIsRejected() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
        ticket.close();

        assertThatThrownBy(() -> chain.escalate(ticket)).isInstanceOf(BusinessRuleException.class);
        assertThat(ticket.getLevel()).isEqualTo(SupportLevel.TIER1);
    }

    @Test
    void chainWithoutMatchingHandlerRejects() {
        EscalationHandler tier1Only = new Tier1EscalationHandler();
        Ticket ticket = TestData.ticketAt(alice, Category.ACCOUNT, SupportLevel.TIER2, Department.ACCOUNT);

        assertThatThrownBy(() -> tier1Only.escalate(ticket)).isInstanceOf(BusinessRuleException.class);
    }
}
