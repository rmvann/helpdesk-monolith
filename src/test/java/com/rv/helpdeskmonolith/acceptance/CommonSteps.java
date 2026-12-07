package com.rv.helpdeskmonolith.acceptance;

import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.Role;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.CommentRepository;
import com.rv.helpdeskmonolith.repository.NotificationRepository;
import com.rv.helpdeskmonolith.repository.TicketRepository;
import com.rv.helpdeskmonolith.repository.UserRepository;
import com.rv.helpdeskmonolith.service.TicketService;
import com.rv.helpdeskmonolith.service.command.CommandHistory;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;

import static org.assertj.core.api.Assertions.assertThat;

/** Hooks and checks shared by many features. */
public class CommonSteps {

    private final ScenarioContext context;
    private final TestSupport support;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final NotificationRepository notificationRepository;
    private final CommandHistory commandHistory;
    private final MutableClock clock;
    private final TicketService ticketService;

    public CommonSteps(ScenarioContext context, TestSupport support, UserRepository userRepository,
                       TicketRepository ticketRepository, CommentRepository commentRepository,
                       NotificationRepository notificationRepository, CommandHistory commandHistory,
                       MutableClock clock, TicketService ticketService) {
        this.context = context;
        this.support = support;
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.notificationRepository = notificationRepository;
        this.commandHistory = commandHistory;
        this.clock = clock;
        this.ticketService = ticketService;
    }

    /** Every scenario starts with the sample users and no tickets, comments or notifications. */
    @Before
    public void resetData() {
        notificationRepository.deleteAllInBatch();
        commentRepository.deleteAllInBatch();
        ticketRepository.deleteAllInBatch();
        commandHistory.clear();
        clock.reset();
    }

    @After
    public void failOnUncheckedError() {
        if (context.hasUncheckedError()) {
            throw new AssertionError("A step failed unexpectedly: " + context.error().getMessage(), context.error());
        }
    }

    @Given("the application is running with sample data")
    public void theApplicationIsRunningWithSampleData() {
        assertThat(userRepository.count()).isGreaterThanOrEqualTo(9);
    }

    @Then("the action is rejected with {string}")
    public void theActionIsRejectedWith(String message) {
        RuntimeException error = context.takeError();
        assertThat(error).isInstanceOf(BusinessRuleException.class).hasMessage(message);
    }

    @Then("the ticket status is {string}")
    public void theTicketStatusIs(String status) {
        assertThat(currentTicket().getStatus()).isEqualTo(TicketStatus.valueOf(status));
    }

    @Then("the ticket level is {string}")
    public void theTicketLevelIs(String level) {
        assertThat(currentTicket().getLevel()).isEqualTo(SupportLevel.valueOf(level));
    }

    @Then("the ticket is assigned to {string}")
    public void theTicketIsAssignedTo(String agentName) {
        assertThat(currentTicket().getAssignedAgent()).isEqualTo(support.user(agentName));
    }

    @Then("the ticket has no assigned agent")
    public void theTicketHasNoAssignedAgent() {
        assertThat(currentTicket().getAssignedAgent()).isNull();
    }

    @Then("the ticket appears in the Tier 1 active ticket list")
    public void theTicketAppearsInTheTier1ActiveTicketList() {
        assertThat(ticketService.activeTicketsForAgent(support.user("Dan"), null))
                .extracting(Ticket::getId).contains(context.ticketId());
    }

    @Then("the ticket appears in the {word} department's active ticket list")
    public void theTicketAppearsInTheDepartmentList(String departmentName) {
        Department department = Department.valueOf(departmentName.toUpperCase());
        User specialist = userRepository.findAll().stream()
                .filter(user -> user.getRole() == Role.TIER2 && user.getDepartment() == department)
                .findFirst().orElseThrow();
        assertThat(ticketService.activeTicketsForAgent(specialist, null))
                .extracting(Ticket::getId).contains(context.ticketId());
    }

    @Then("{string} receives a notification")
    public void receivesANotification(String name) {
        assertThat(notificationRepository.countByRecipientAndReadFalse(support.user(name))).isPositive();
    }

    private Ticket currentTicket() {
        return support.ticket(context.ticketId());
    }
}
