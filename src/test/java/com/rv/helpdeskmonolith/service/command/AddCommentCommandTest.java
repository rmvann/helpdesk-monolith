package com.rv.helpdeskmonolith.service.command;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AddCommentCommandTest {

    private final User alice = TestData.customer("Alice");
    private final User dan = TestData.tier1("Dan");

    @Test
    void agentCommentClaimsTicketAndUndoReversesIt() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
        AddCommentCommand command = new AddCommentCommand(dan, "Try again", TestData.NOW);

        Comment comment = command.execute(ticket);

        assertThat(comment.getText()).isEqualTo("Try again");
        assertThat(comment.getAuthor()).isEqualTo(dan);
        assertThat(command.comment()).isSameAs(comment);
        assertThat(command.claimedTicket()).isTrue();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_CUSTOMER);

        command.undo(ticket);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
        assertThat(ticket.getAssignedAgent()).isNull();
    }

    @Test
    void customerCommentReturnsTicketToAgent() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
        ticket.agentCommented(dan);
        AddCommentCommand command = new AddCommentCommand(alice, "Still broken", TestData.NOW);

        command.execute(ticket);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
        assertThat(ticket.getAssignedAgent()).isEqualTo(dan);
        assertThat(command.claimedTicket()).isFalse();
    }

    @Test
    void undoKeepsAgentWhoAlreadyOwnedTicket() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
        ticket.assignTo(dan);
        AddCommentCommand command = new AddCommentCommand(dan, "Follow-up", TestData.NOW);

        command.execute(ticket);
        command.undo(ticket);

        assertThat(ticket.getAssignedAgent()).isEqualTo(dan);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
    }

    @Test
    void commentOnClosedTicketFails() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);
        ticket.close();

        assertThatThrownBy(() -> new AddCommentCommand(dan, "Hi", TestData.NOW).execute(ticket))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void undoBeforeExecuteFails() {
        Ticket ticket = TestData.ticket(alice, Category.ACCOUNT);

        assertThatThrownBy(() -> new AddCommentCommand(dan, "Hi", TestData.NOW).undo(ticket))
                .isInstanceOf(IllegalStateException.class);
    }
}
