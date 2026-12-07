package com.rv.helpdeskmonolith.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Switches the acting user from the dropdown in the page header (UC-1). */
@Controller
public class ActingUserController {

    private final ActingUserSession actingUserSession;

    public ActingUserController(ActingUserSession actingUserSession) {
        this.actingUserSession = actingUserSession;
    }

    @PostMapping("/acting-user")
    public String selectUser(@RequestParam Long userId, HttpSession session) {
        actingUserSession.select(session, userId);
        return "redirect:/";
    }
}
