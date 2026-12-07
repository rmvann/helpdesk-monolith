package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The permission rules shared by TicketService and CommentService. */
class TicketAccessPolicyTest {

    private final Clock clock =
            Clock.fixed(TestData.NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final TicketAccessPolicy policy = new TicketAccessPolicy(clock);

    private final User alice = TestData.customer("Alice");
    private final User bob = TestData.customer("Bob");
    private final User dan = TestData.tier1("Dan");
    private final User eve = TestData.tier1("Eve");
    private final User frank = TestData.tier2("Frank", Department.BILLING);
    private final User grace = TestData.tier2("Grace", Department.TECHNICAL);
    private final User maria = TestData.manager("Maria");

    private final Ticket tier1 = TestData.ticket(alice, Category.BILLING);
    private final Ticket tier2Billing =
            TestData.ticketAt(alice, Category.TECHNICAL, SupportLevel.TIER2, Department.BILLING);
    private final Ticket managerTicket =
            TestData.ticketAt(alice, Category.ACCOUNT, SupportLevel.MANAGER, Department.ACCOUNT);

    @Nested
    class View {

        @Test
        void eachRoleSeesOnlyTicketsAtTheirLevelAndDepartment() {
            assertThat(policy.canView(alice, tier1)).isTrue();
            assertThat(policy.canView(bob, tier1)).isFalse();

            assertThat(policy.canView(dan, tier1)).isTrue();
            assertThat(policy.canView(dan, tier2Billing)).isFalse();

            // department saved on the ticket counts, not the current category
            assertThat(policy.canView(frank, tier2Billing)).isTrue();
            assertThat(policy.canView(grace, tier2Billing)).isFalse();
            assertThat(policy.canView(frank, tier1)).isFalse();

            assertThat(policy.canView(maria, tier1)).isTrue();
            assertThat(policy.canView(maria, tier2Billing)).isTrue();
            assertThat(policy.canView(maria, managerTicket)).isTrue();
        }

        @Test
        void requireViewableReportsHiddenTicketAsNotFound() {
            assertThatCode(() -> policy.requireViewable(alice, tier1)).doesNotThrowAnyException();
            assertThatThrownBy(() -> policy.requireViewable(bob, tier1))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage("Ticket #" + tier1.getId() + " not found.");
        }
    }

    @Nested
    class WorkOn {

        @Test
        void agentWorksOnFreeOrOwnTicketsInTheirQueue() {
            assertThat(policy.canWorkOn(dan, tier1)).isTrue();
            assertThat(policy.canWorkOn(frank, tier2Billing)).isTrue();
            assertThat(policy.canWorkOn(maria, managerTicket)).isTrue();
            tier1.assignTo(dan);
            assertThat(policy.canWorkOn(dan, tier1)).isTrue();
        }

        @Test
        void otherQueuesOtherAgentsTicketsAndCustomersAreRefused() {
            tier1.assignTo(dan);
            assertThat(policy.canWorkOn(eve, tier1)).isFalse();
            assertThat(policy.canWorkOn(grace, tier2Billing)).isFalse();
            assertThat(policy.canWorkOn(maria, tier2Billing)).isFalse();
            assertThat(policy.canWorkOn(alice, tier1)).isFalse();
        }

        @Test
        void requireWorkableAcceptsOwnQueue() {
            assertThatCode(() -> policy.requireWorkable(frank, tier2Billing)).doesNotThrowAnyException();
        }

        @Test
        void requireWorkableRejectsOtherQueuesAndCustomers() {
            assertThatThrownBy(() -> policy.requireWorkable(grace, tier2Billing))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("This ticket is not in your queue.");
            assertThatThrownBy(() -> policy.requireWorkable(alice, tier1))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("Only agents can do this.");
        }
    }

    @Nested
    class Comment_ {

        @Test
        void ownerAndQueueAgentMayComment() {
            assertThat(policy.canComment(alice, tier1)).isTrue();
            assertThat(policy.canComment(dan, tier1)).isTrue();
        }

        @Test
        void otherCustomerOtherAgentAndClosedTicketMayNot() {
            assertThat(policy.canComment(bob, tier1)).isFalse();
            assertThat(policy.canComment(frank, tier1)).isFalse();
            tier1.close();
            assertThat(policy.canComment(alice, tier1)).isFalse();
        }
    }

    @Nested
    class Cancel {

        @Test
        void ownerMayCancelOpenTicket() {
            assertThat(policy.canCancel(alice, tier1)).isTrue();
        }

        @Test
        void othersAndClosedTicketsCannotBeCancelled() {
            assertThat(policy.canCancel(bob, tier1)).isFalse();
            assertThat(policy.canCancel(dan, tier1)).isFalse();
            tier1.close();
            assertThat(policy.canCancel(alice, tier1)).isFalse();
        }
    }

    @Nested
    class CloseAndUnassign {

        @Test
        void assignedAgentMayCloseAndUnassign() {
            tier1.assignTo(dan);
            assertThat(policy.canClose(dan, tier1)).isTrue();
            assertThat(policy.canUnassign(dan, tier1)).isTrue();
        }

        @Test
        void unassignedOtherAgentOrClosedTicketMayNot() {
            assertThat(policy.canClose(dan, tier1)).isFalse();
            assertThat(policy.canUnassign(dan, tier1)).isFalse();
            tier1.assignTo(dan);
            assertThat(policy.canClose(eve, tier1)).isFalse();
            assertThat(policy.canUnassign(alice, tier1)).isFalse();
            tier1.close();
            assertThat(policy.canClose(dan, tier1)).isFalse();
            assertThat(policy.canUnassign(dan, tier1)).isFalse();
        }

        @Test
        void requireAssigned() {
            tier1.assignTo(dan);
            assertThatCode(() -> policy.requireAssigned(dan, tier1)).doesNotThrowAnyException();
            assertThatThrownBy(() -> policy.requireAssigned(eve, tier1))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("This ticket is not assigned to you.");
        }
    }

    @Nested
    class Escalate {

        @Test
        void queueAgentBelowManagerMayEscalate() {
            assertThat(policy.canEscalate(dan, tier1)).isTrue();
            assertThat(policy.canEscalate(frank, tier2Billing)).isTrue();
        }

        @Test
        void managerLevelOtherQueueAndClosedTicketMayNot() {
            assertThat(policy.canEscalate(maria, managerTicket)).isFalse();
            assertThat(policy.canEscalate(grace, tier2Billing)).isFalse();
            assertThat(policy.canEscalate(alice, tier1)).isFalse();
            tier1.close();
            assertThat(policy.canEscalate(dan, tier1)).isFalse();
        }
    }

    @Nested
    class ChangeCategory {

        @Test
        void tier1AndTier2MayChangeCategoryInTheirQueue() {
            assertThat(policy.canChangeCategory(dan, tier1)).isTrue();
            assertThat(policy.canChangeCategory(frank, tier2Billing)).isTrue();
        }

        @Test
        void managerCustomerOtherQueueAndClosedTicketMayNot() {
            assertThat(policy.canChangeCategory(maria, managerTicket)).isFalse();
            assertThat(policy.canChangeCategory(alice, tier1)).isFalse();
            assertThat(policy.canChangeCategory(grace, tier2Billing)).isFalse();
            tier1.close();
            assertThat(policy.canChangeCategory(dan, tier1)).isFalse();
        }

        @Test
        void requireRecategorizer() {
            assertThatCode(() -> policy.requireRecategorizer(dan)).doesNotThrowAnyException();
            assertThatThrownBy(() -> policy.requireRecategorizer(maria))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessage("Only Tier 1 and Tier 2 agents can change the category.");
        }
    }

    @Nested
    class Undo {

        private Comment comment(User author, LocalDateTime createdAt, long id) {
            Comment comment = new Comment(tier1, author, "Text", createdAt);
            ReflectionTestUtils.setField(comment, "id", id);
            return comment;
        }

        @Test
        void agentMayUndoOwnLatestCommentWithinOneMinute() {
            Comment mine = comment(dan, TestData.NOW.minusSeconds(59), 1L);

            assertThat(policy.canUndo(dan, tier1, mine, mine)).isTrue();
        }

        @Test
        void oldRepliedToOthersOrClosedCommentsCannotBeUndone() {
            Comment mine = comment(dan, TestData.NOW.minusSeconds(10), 1L);
            Comment old = comment(dan, TestData.NOW.minusSeconds(60), 2L);
            Comment reply = comment(alice, TestData.NOW, 3L);

            assertThat(policy.canUndo(dan, tier1, old, old)).isFalse();
            assertThat(policy.canUndo(dan, tier1, mine, reply)).isFalse();
            assertThat(policy.canUndo(eve, tier1, mine, mine)).isFalse();
            assertThat(policy.canUndo(alice, tier1, mine, mine)).isFalse();
            assertThat(policy.canUndo(dan, tier1, null, mine)).isFalse();
            assertThat(policy.canUndo(dan, tier1, mine, null)).isFalse();
            tier1.close();
            assertThat(policy.canUndo(dan, tier1, mine, mine)).isFalse();
        }
    }

    @Nested
    class Roles {

        @Test
        void requireRoleAcceptsMatchingUser() {
            assertThatCode(() -> policy.requireCustomer(alice)).doesNotThrowAnyException();
            assertThatCode(() -> policy.requireAgent(dan)).doesNotThrowAnyException();
            assertThatCode(() -> policy.requireManager(maria)).doesNotThrowAnyException();
        }

        @Test
        void requireRoleRejectsOtherUsersWithTheSameMessages() {
            assertThatThrownBy(() -> policy.requireCustomer(dan))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("Only customers can do this.");
            assertThatThrownBy(() -> policy.requireAgent(alice))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("Only agents can do this.");
            assertThatThrownBy(() -> policy.requireAgent(alice, "Only agents can undo comments."))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("Only agents can undo comments.");
            assertThatThrownBy(() -> policy.requireManager(dan))
                    .isInstanceOf(BusinessRuleException.class).hasMessage("Only the manager can see every ticket.");
        }
    }
}
