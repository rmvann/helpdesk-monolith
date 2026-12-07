package com.rv.helpdeskmonolith.acceptance;

import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.TicketRepository;
import com.rv.helpdeskmonolith.service.TicketFactory;
import com.rv.helpdeskmonolith.service.TicketService;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Setting up tickets, and the ticket use cases UC-2, UC-3, UC-5, UC-6, UC-7 and UC-8. */
public class TicketSteps {

    private final ScenarioContext context;
    private final TestSupport support;
    private final TicketFactory ticketFactory;
    private final TicketRepository ticketRepository;
    private final TicketService ticketService;
    private final Clock clock;

    public TicketSteps(ScenarioContext context, TestSupport support, TicketFactory ticketFactory,
                       TicketRepository ticketRepository, TicketService ticketService, Clock clock) {
        this.context = context;
        this.support = support;
        this.ticketFactory = ticketFactory;
        this.ticketRepository = ticketRepository;
        this.ticketService = ticketService;
        this.clock = clock;
    }

    // ---- Given: ticket set-up ----

    @Given("{string} has a ticket titled {string}")
    public void hasATicketTitled(String customer, String title) {
        save("ticket", newTicket(customer, title, Category.ACCOUNT), null, TicketStatus.AWAITING_AGENT);
    }

    @Given("an unassigned ticket from {string} in status {string}")
    public void anUnassignedTicketFromInStatus(String customer, String status) {
        save("ticket", newTicket(customer, "Login problem", Category.ACCOUNT), null, TicketStatus.valueOf(status));
    }

    @Given("an unassigned ticket in status {string}")
    public void anUnassignedTicketInStatus(String status) {
        anUnassignedTicketFromInStatus("Alice", status);
    }

    @Given("a ticket from {string} in status {string}")
    public void aTicketFromInStatus(String customer, String status) {
        anUnassignedTicketFromInStatus(customer, status);
    }

    @Given("a ticket from {string} assigned to {string} in status {string}")
    public void aTicketFromAssignedToInStatus(String customer, String agent, String status) {
        save("ticket", newTicket(customer, "Login problem", Category.ACCOUNT), support.user(agent),
                TicketStatus.valueOf(status));
    }

    @Given("a ticket from {string} assigned to {string}")
    public void aTicketFromAssignedTo(String customer, String agent) {
        aTicketFromAssignedToInStatus(customer, agent, "AWAITING_AGENT");
    }

    @Given("a ticket assigned to {string}")
    public void aTicketAssignedTo(String agent) {
        aTicketFromAssignedToInStatus("Alice", agent, "AWAITING_AGENT");
    }

    @Given("a ticket assigned to {string} in status {string}")
    public void aTicketAssignedToInStatus(String agent, String status) {
        aTicketFromAssignedToInStatus("Alice", agent, status);
    }

    @Given("a Tier 1 ticket in category {string} assigned to {string}")
    public void aTier1TicketInCategoryAssignedTo(String category, String agent) {
        save(category, newTicket("Alice", category + " problem", Category.valueOf(category)),
                support.user(agent), TicketStatus.AWAITING_AGENT);
    }

    @Given("a Tier 2 ticket in category {string}")
    public void aTier2TicketInCategory(String categoryName) {
        Category category = Category.valueOf(categoryName);
        Ticket ticket = newTicket("Alice", categoryName + " problem", category);
        ticket.moveTo(SupportLevel.TIER2, category.getDepartment());
        save(categoryName, ticket, null, TicketStatus.AWAITING_AGENT);
    }

    @Given("a ticket at the {string} level")
    public void aTicketAtTheLevel(String levelName) {
        SupportLevel level = SupportLevel.valueOf(levelName);
        Ticket ticket = newTicket("Alice", levelName + " problem", Category.ACCOUNT);
        ticket.moveTo(level, level == SupportLevel.TIER1 ? null : Department.ACCOUNT);
        save(levelName, ticket, null, TicketStatus.AWAITING_AGENT);
    }

    // ---- UC-2 ----

    @Given("I am acting as customer {string}")
    public void iAmActingAsCustomer(String name) {
        context.setActingUser(support.user(name));
    }

    @When("I create a ticket titled {string} in category {string}")
    public void iCreateATicket(String title, String category) {
        context.attempt(() -> {
            Ticket ticket = ticketService.createTicket(context.actingUser(), title, Category.valueOf(category),
                    "Created by an acceptance test");
            context.rememberTicket("ticket", ticket);
        });
    }

    @Then("no ticket is created")
    public void noTicketIsCreated() {
        assertThat(ticketRepository.count()).isZero();
    }

    // ---- UC-3 ----

    @Then("my active ticket list contains only the {string} ticket")
    public void myActiveTicketListContainsOnly(String key) {
        List<Ticket> tickets = ticketService.activeTicketsForAgent(context.actingUser(), null);
        assertThat(tickets).extracting(Ticket::getId).containsExactly(context.ticketId(key));
    }

    @Given("a Tier 1 ticket titled {string} created {int} minute(s) ago")
    public void aTier1TicketCreatedMinutesAgo(String title, int minutes) {
        Ticket ticket = ticketFactory.createAt(support.user("Alice"), title, Category.ACCOUNT,
                "Acceptance test ticket", LocalDateTime.now(clock).minusMinutes(minutes));
        save(title, ticket, null, TicketStatus.AWAITING_AGENT);
    }

    @When("I sort my active tickets by {string}")
    public void iSortMyActiveTicketsBy(String sortKey) {
        context.setTicketList(ticketService.activeTicketsForAgent(context.actingUser(), sortKey));
    }

    @Then("my active tickets are in the order {string}, {string}")
    public void myActiveTicketsAreInTheOrder(String first, String second) {
        assertThat(context.ticketList()).extracting(Ticket::getTitle).containsExactly(first, second);
    }

    @When("I change the category of the ticket to {string}")
    public void iChangeTheCategoryOfTheTicketTo(String category) {
        context.attempt(() -> ticketService.changeCategory(context.ticketId(), context.actingUser(),
                Category.valueOf(category)));
    }

    @When("the manager lists all tickets using {string}")
    public void theManagerListsAllTicketsUsing(String sortKey) {
        context.setTicketList(ticketService.allTicketsForManager(support.user("Maria"), sortKey));
    }

    @Then("the list contains the {string} and {string} tickets")
    public void theListContainsTheTickets(String firstKey, String secondKey) {
        assertThat(context.ticketList()).extracting(Ticket::getId)
                .containsExactlyInAnyOrder(context.ticketId(firstKey), context.ticketId(secondKey));
    }

    // ---- UC-5 ----

    @When("{string} unassigns himself/herself/themselves")
    public void unassigns(String agent) {
        context.attempt(() -> ticketService.unassign(context.ticketId(), support.user(agent)));
    }

    // ---- UC-6 ----

    @When("{string} escalates the ticket")
    public void escalatesTheTicket(String agent) {
        context.attempt(() -> ticketService.escalate(context.ticketId(), support.user(agent)));
    }

    @When("{string} changes the category to {string}")
    public void changesTheCategoryTo(String agent, String category) {
        context.attempt(() -> ticketService.changeCategory(context.ticketId(), support.user(agent),
                Category.valueOf(category)));
    }

    @When("the manager tries to escalate it")
    public void theManagerTriesToEscalateIt() {
        escalatesTheTicket("Maria");
    }

    @Then("the escalation is rejected")
    public void theEscalationIsRejected() {
        assertThat(context.takeError()).hasMessage("Ticket is already at the highest level.");
        assertThat(support.ticket(context.ticketId()).getLevel()).isEqualTo(SupportLevel.MANAGER);
    }

    // ---- UC-7, UC-8 ----

    @When("{string} closes the ticket")
    public void closesTheTicket(String agent) {
        context.attempt(() -> ticketService.close(context.ticketId(), support.user(agent)));
    }

    @When("{string} cancels the ticket")
    public void cancelsTheTicket(String customer) {
        context.attempt(() -> ticketService.cancel(context.ticketId(), support.user(customer)));
    }

    @Then("the ticket is not in {string}'s active tickets")
    public void theTicketIsNotInActiveTickets(String customer) {
        assertThat(ticketService.activeTicketsForCustomer(support.user(customer)))
                .extracting(Ticket::getId).doesNotContain(context.ticketId());
    }

    // ---- helpers ----

    private Ticket newTicket(String customer, String title, Category category) {
        return ticketFactory.create(support.user(customer), title, category, "Acceptance test ticket");
    }

    private void save(String key, Ticket ticket, User agent, TicketStatus status) {
        ticket.assignTo(agent);
        ticket.changeStatus(status);
        context.rememberTicket(key, ticketRepository.save(ticket));
    }
}
