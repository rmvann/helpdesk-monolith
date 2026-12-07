package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.CommentRepository;
import com.rv.helpdeskmonolith.repository.TicketRepository;
import com.rv.helpdeskmonolith.service.command.CommandHistory;
import com.rv.helpdeskmonolith.service.notification.CommentObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private TicketService ticketService;
    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private CommentRepository commentRepository;
    @Mock
    private CommentObserver observer;

    private final MovableClock clock = new MovableClock(TestData.NOW.toInstant(ZoneOffset.UTC));
    private final AtomicLong commentIds = new AtomicLong();
    private CommentService commentService;

    private final User alice = TestData.customer("Alice");
    private final User dan = TestData.tier1("Dan");
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        commentService = new CommentService(ticketService, ticketRepository, commentRepository,
                new CommandHistory(), List.of(observer), clock);
        ticket = TestData.ticket(alice, Category.ACCOUNT);
        lenient().when(ticketService.getTicketForUser(ticket.getId(), dan)).thenReturn(ticket);
        lenient().when(ticketService.getTicketForUser(ticket.getId(), alice)).thenReturn(ticket);
        // give saved comments an id, like the database would
        lenient().when(commentRepository.save(any())).thenAnswer(invocation -> {
            Comment comment = invocation.getArgument(0);
            ReflectionTestUtils.setField(comment, "id", commentIds.incrementAndGet());
            lenient().when(commentRepository.findFirstByTicketOrderByCreatedAtDescIdDesc(ticket))
                    .thenReturn(Optional.of(comment));
            return comment;
        });
    }

    @Test
    void agentCommentClaimsTicketAndNotifiesObservers() {
        Comment comment = commentService.addComment(ticket.getId(), dan, "  Try resetting  ");

        assertThat(comment.getText()).isEqualTo("Try resetting");
        assertThat(ticket.getAssignedAgent()).isEqualTo(dan);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_CUSTOMER);
        verify(ticketService).checkAgentCanWorkOn(ticket, dan);
        verify(ticketRepository).save(ticket);
        verify(observer).onCommentAdded(comment);
    }

    @Test
    void customerCommentReturnsTicketToAgent() {
        ticket.agentCommented(dan);

        commentService.addComment(ticket.getId(), alice, "That didn't work");

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
        verify(ticketService, never()).checkAgentCanWorkOn(any(), any());
    }

    @Test
    void emptyCommentIsRejected() {
        assertThatThrownBy(() -> commentService.addComment(ticket.getId(), dan, "   "))
                .isInstanceOf(BusinessRuleException.class).hasMessage("Comment cannot be empty.");
        verify(commentRepository, never()).save(any());
        verify(observer, never()).onCommentAdded(any());
    }

    @Test
    void commentOutsideAgentQueueIsRejected() {
        doThrow(new BusinessRuleException("This ticket is not in your queue."))
                .when(ticketService).checkAgentCanWorkOn(ticket, dan);

        assertThatThrownBy(() -> commentService.addComment(ticket.getId(), dan, "Hi"))
                .isInstanceOf(BusinessRuleException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    void commentOnClosedTicketIsRejected() {
        ticket.close();

        assertThatThrownBy(() -> commentService.addComment(ticket.getId(), alice, "Hello?"))
                .isInstanceOf(BusinessRuleException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    void commentsForReturnsTicketComments() {
        Comment comment = new Comment(ticket, alice, "Hi", TestData.NOW);
        when(commentRepository.findByTicketOrderByCreatedAtAscIdAsc(ticket)).thenReturn(List.of(comment));

        assertThat(commentService.commentsFor(ticket)).containsExactly(comment);
    }

    @Test
    void commentsForReturnsEmptyListWithoutComments() {
        when(commentRepository.findByTicketOrderByCreatedAtAscIdAsc(ticket)).thenReturn(List.of());

        assertThat(commentService.commentsFor(ticket)).isEmpty();
    }

    @Test
    void undoWithinOneMinuteRestoresPreviousState() {
        Comment comment = commentService.addComment(ticket.getId(), dan, "Try resetting");
        clock.advanceSeconds(10);

        assertThat(commentService.canUndo(ticket, dan)).isTrue();
        commentService.undoLastComment(ticket.getId(), dan);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.AWAITING_AGENT);
        assertThat(ticket.getAssignedAgent()).isNull();
        verify(commentRepository).deleteById(comment.getId());
        assertThat(commentService.canUndo(ticket, dan)).isFalse();
    }

    @Test
    void undoAfterOneMinuteIsRejected() {
        commentService.addComment(ticket.getId(), dan, "Try resetting");
        clock.advanceSeconds(61);

        assertThat(commentService.canUndo(ticket, dan)).isFalse();
        assertThatThrownBy(() -> commentService.undoLastComment(ticket.getId(), dan))
                .isInstanceOf(BusinessRuleException.class);
        verify(commentRepository, never()).deleteById(any());
    }

    @Test
    void undoAfterCustomerReplyIsRejected() {
        commentService.addComment(ticket.getId(), dan, "Try resetting");
        commentService.addComment(ticket.getId(), alice, "Didn't work");

        assertThat(commentService.canUndo(ticket, dan)).isFalse();
        assertThatThrownBy(() -> commentService.undoLastComment(ticket.getId(), dan))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void customersCannotUndo() {
        commentService.addComment(ticket.getId(), alice, "Hello");

        assertThat(commentService.canUndo(ticket, alice)).isFalse();
        assertThatThrownBy(() -> commentService.undoLastComment(ticket.getId(), alice))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void undoAfterCloseIsRejected() {
        commentService.addComment(ticket.getId(), dan, "Fixed");
        ticket.close();

        assertThat(commentService.canUndo(ticket, dan)).isFalse();
    }

    /** A clock the test can move forward. */
    private static final class MovableClock extends Clock {
        private Instant instant;

        MovableClock(Instant start) {
            this.instant = start;
        }

        void advanceSeconds(long seconds) {
            instant = instant.plusSeconds(seconds);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
