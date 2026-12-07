package com.rv.helpdeskmonolith.acceptance;

import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import io.cucumber.spring.ScenarioScope;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** State shared between step classes during one scenario. */
@Component
@ScenarioScope
public class ScenarioContext {

    private final Map<String, Long> ticketIdsByKey = new HashMap<>();
    private final MockHttpSession session = new MockHttpSession();

    private Long ticketId;
    private User actingUser;
    private RuntimeException error;
    private boolean errorChecked;
    private String commentText;
    private int pageStatus;
    private String pageBody = "";
    private List<Ticket> ticketList = List.of();

    /** Remembers a ticket as "the ticket", and also under a key such as "BILLING" or "MANAGER". */
    public void rememberTicket(String key, Ticket ticket) {
        ticketIdsByKey.put(key, ticket.getId());
        ticketId = ticket.getId();
    }

    public Long ticketId() {
        if (ticketId == null) {
            throw new IllegalStateException("No ticket in this scenario yet.");
        }
        return ticketId;
    }

    public Long ticketId(String key) {
        Long id = ticketIdsByKey.get(key);
        if (id == null) {
            throw new IllegalStateException("No ticket remembered as " + key);
        }
        return id;
    }

    /** Runs an action that may break a rule, keeping the error for a later "rejected" step. */
    public void attempt(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            error = e;
            errorChecked = false;
        }
    }

    public RuntimeException takeError() {
        errorChecked = true;
        return error;
    }

    public boolean hasUncheckedError() {
        return error != null && !errorChecked;
    }

    public RuntimeException error() {
        return error;
    }

    public MockHttpSession session() {
        return session;
    }

    public User actingUser() {
        if (actingUser == null) {
            throw new IllegalStateException("No acting user in this scenario yet.");
        }
        return actingUser;
    }

    public void setActingUser(User actingUser) {
        this.actingUser = actingUser;
    }

    public String commentText() {
        return commentText;
    }

    public void setCommentText(String commentText) {
        this.commentText = commentText;
    }

    public int pageStatus() {
        return pageStatus;
    }

    public String pageBody() {
        return pageBody;
    }

    public void setPage(int status, String body) {
        this.pageStatus = status;
        this.pageBody = body;
    }

    public List<Ticket> ticketList() {
        return ticketList;
    }

    public void setTicketList(List<Ticket> ticketList) {
        this.ticketList = ticketList;
    }
}
