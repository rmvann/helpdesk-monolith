package com.rv.helpdeskmonolith.web;

import com.rv.helpdeskmonolith.service.NotificationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/** Opens a notification from the bell popup (UC-10). */
@Controller
public class NotificationController {

    private final NotificationService notificationService;
    private final ActingUserSession actingUserSession;

    public NotificationController(NotificationService notificationService, ActingUserSession actingUserSession) {
        this.notificationService = notificationService;
        this.actingUserSession = actingUserSession;
    }

    @PostMapping("/notifications/{id}/open")
    public String open(@PathVariable Long id, HttpSession session) {
        Long ticketId = notificationService.openNotification(id, actingUserSession.require(session));
        return "redirect:/tickets/" + ticketId;
    }
}
