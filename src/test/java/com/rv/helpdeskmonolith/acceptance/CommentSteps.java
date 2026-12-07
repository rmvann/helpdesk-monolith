package com.rv.helpdeskmonolith.acceptance;

import com.rv.helpdeskmonolith.repository.CommentRepository;
import com.rv.helpdeskmonolith.service.CommentService;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-4 Comment on a ticket and UC-9 Undo a comment. */
public class CommentSteps {

    private final ScenarioContext context;
    private final TestSupport support;
    private final CommentService commentService;
    private final CommentRepository commentRepository;
    private final MutableClock clock;

    public CommentSteps(ScenarioContext context, TestSupport support, CommentService commentService,
                        CommentRepository commentRepository, MutableClock clock) {
        this.context = context;
        this.support = support;
        this.commentService = commentService;
        this.commentRepository = commentRepository;
        this.clock = clock;
    }

    @Given("{string} has commented on the ticket")
    public void hasCommentedOnTheTicket(String author) {
        String text = "A comment from " + author;
        commentService.addComment(context.ticketId(), support.user(author), text);
        context.setCommentText(text);
    }

    @Given("agent {string} commented on it {int} seconds ago")
    public void agentCommentedOnItSecondsAgo(String agent, int seconds) {
        commentService.addComment(context.ticketId(), support.user(agent), "Have you tried restarting?");
        clock.advance(Duration.ofSeconds(seconds));
    }

    @When("Tier 1 agent {string} comments {string}")
    public void tier1AgentComments(String agent, String text) {
        comments(agent, text);
    }

    @When("{string} comments {string}")
    public void comments(String author, String text) {
        context.attempt(() -> commentService.addComment(context.ticketId(), support.user(author), text));
    }

    @When("{string} undoes his/her/their comment")
    public void undoesComment(String agent) {
        context.attempt(() -> commentService.undoLastComment(context.ticketId(), support.user(agent)));
    }

    @Then("the comment is removed")
    public void theCommentIsRemoved() {
        assertThat(commentRepository.findByTicketOrderByCreatedAtAscIdAsc(support.ticket(context.ticketId())))
                .isEmpty();
    }
}
