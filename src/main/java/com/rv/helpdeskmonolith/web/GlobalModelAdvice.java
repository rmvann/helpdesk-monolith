package com.rv.helpdeskmonolith.web;

import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.service.NotificationService;
import com.rv.helpdeskmonolith.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Optional;

/** Adds what the page header needs to every page: the user dropdown and the notification bell. */
@ControllerAdvice
public class GlobalModelAdvice {

    private final UserService userService;
    private final NotificationService notificationService;
    private final ActingUserSession actingUserSession;

    public GlobalModelAdvice(UserService userService, NotificationService notificationService,
                             ActingUserSession actingUserSession) {
        this.userService = userService;
        this.notificationService = notificationService;
        this.actingUserSession = actingUserSession;
    }

    @ModelAttribute
    public void addHeaderData(Model model, HttpSession session) {
        Optional<User> currentUser = actingUserSession.current(session);
        model.addAttribute("users", userService.findAll());
        model.addAttribute("currentUser", currentUser.orElse(null));
        model.addAttribute("notifications",
                currentUser.map(notificationService::notificationsFor).orElse(List.of()));
        model.addAttribute("unreadCount",
                currentUser.map(notificationService::unreadCount).orElse(0L));
    }
}
