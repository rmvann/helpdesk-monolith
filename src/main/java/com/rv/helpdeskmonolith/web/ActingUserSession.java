package com.rv.helpdeskmonolith.web;

import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.service.NotFoundException;
import com.rv.helpdeskmonolith.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Remembers which sample user the browser is acting as (UC-1). There is no login. */
@Component
public class ActingUserSession {

    static final String SESSION_KEY = "actingUserId";

    private final UserService userService;

    public ActingUserSession(UserService userService) {
        this.userService = userService;
    }

    public Optional<User> current(HttpSession session) {
        if (!(session.getAttribute(SESSION_KEY) instanceof Long userId)) {
            return Optional.empty();
        }
        try {
            return Optional.of(userService.getById(userId));
        } catch (NotFoundException e) {
            session.removeAttribute(SESSION_KEY);
            return Optional.empty();
        }
    }

    public User require(HttpSession session) {
        return current(session).orElseThrow(NoActingUserException::new);
    }

    public void select(HttpSession session, Long userId) {
        User user = userService.getById(userId);
        session.setAttribute(SESSION_KEY, user.getId());
    }
}
