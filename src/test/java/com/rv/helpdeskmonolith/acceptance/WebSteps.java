package com.rv.helpdeskmonolith.acceptance;

import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.Notification;
import com.rv.helpdeskmonolith.domain.Role;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.NotificationRepository;
import com.rv.helpdeskmonolith.repository.UserRepository;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.web.util.HtmlUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Steps that go through the web pages: UC-1 Select acting user, UC-3 views and UC-10 notifications. */
public class WebSteps {

    private static final Pattern UNREAD_COUNT = Pattern.compile("id=\"unread-count\"[^>]*>(\\d+)<");

    private final ScenarioContext context;
    private final TestSupport support;
    private final MockMvc mockMvc;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public WebSteps(ScenarioContext context, TestSupport support, MockMvc mockMvc,
                    UserRepository userRepository, NotificationRepository notificationRepository) {
        this.context = context;
        this.support = support;
        this.mockMvc = mockMvc;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
    }

    // ---- UC-1 ----

    @When("I select the user {string}")
    public void iSelectTheUser(String name) throws Exception {
        actAs(support.user(name));
    }

    @When("I act as {string}")
    public void iActAs(String name) throws Exception {
        actAs(support.user(name));
    }

    @When("I act as the Tier 2 {word} specialist")
    public void iActAsTheTier2Specialist(String departmentName) throws Exception {
        Department department = Department.valueOf(departmentName.toUpperCase());
        User specialist = userRepository.findAll().stream()
                .filter(user -> user.getRole() == Role.TIER2 && user.getDepartment() == department)
                .findFirst().orElseThrow();
        actAs(specialist);
    }

    @Then("I see {word}'s active tickets")
    public void iSeeActiveTickets(String name) {
        assertThat(context.pageStatus()).isEqualTo(200);
        assertThat(context.pageBody()).contains(name + "'s active tickets");
        assertThat(context.pageBody()).contains(support.ticket(context.ticketId()).getTitle());
    }

    @Then("I see the agent ticket lists")
    public void iSeeTheAgentTicketLists() {
        assertThat(context.pageBody()).contains("Active tickets", "My tickets");
    }

    // ---- UC-3 ----

    @When("I open the ticket")
    public void iOpenTheTicket() throws Exception {
        load(get("/tickets/" + context.ticketId()).session(context.session()));
    }

    @Then("I see the ticket")
    public void iSeeTheTicket() {
        assertThat(context.pageStatus()).isEqualTo(200);
        assertThat(context.pageBody())
                .contains("#" + context.ticketId())
                .contains(support.ticket(context.ticketId()).getTitle());
    }

    @Then("I see the comment from {string}")
    public void iSeeTheCommentFrom(String author) {
        assertThat(context.pageBody()).contains(author, context.commentText());
    }

    @Then("the ticket is not found")
    public void theTicketIsNotFound() {
        assertThat(context.pageStatus()).isEqualTo(404);
    }

    // ---- UC-10 ----

    @Then("the bell shows {int} unread notification(s)")
    public void theBellShowsUnreadNotifications(int count) throws Exception {
        load(get("/").session(context.session()));
        Matcher matcher = UNREAD_COUNT.matcher(context.pageBody());
        assertThat(matcher.find()).as("bell badge on the page").isTrue();
        assertThat(Integer.parseInt(matcher.group(1))).isEqualTo(count);
    }

    @When("I open the notification")
    public void iOpenTheNotification() throws Exception {
        Notification notification = notificationRepository
                .findByRecipientOrderByCreatedAtDescIdDesc(context.actingUser()).getFirst();
        MockHttpServletResponse response = mockMvc.perform(
                post("/notifications/" + notification.getId() + "/open").session(context.session()))
                .andReturn().getResponse();
        assertThat(response.getRedirectedUrl()).isEqualTo("/tickets/" + context.ticketId());
        load(get(response.getRedirectedUrl()).session(context.session()));
    }

    @Then("the popup says {string}")
    public void thePopupSays(String text) {
        assertThat(context.pageBody()).contains(text);
    }

    // ---- helpers ----

    private void actAs(User user) throws Exception {
        mockMvc.perform(post("/acting-user").param("userId", user.getId().toString()).session(context.session()));
        context.setActingUser(user);
        load(get("/").session(context.session()));
    }

    private void load(RequestBuilder request) throws Exception {
        MockHttpServletResponse response = mockMvc.perform(request).andReturn().getResponse();
        context.setPage(response.getStatus(), HtmlUtils.htmlUnescape(response.getContentAsString()));
    }
}
