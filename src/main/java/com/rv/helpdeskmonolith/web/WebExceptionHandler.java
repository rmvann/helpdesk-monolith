package com.rv.helpdeskmonolith.web;

import com.rv.helpdeskmonolith.domain.BusinessRuleException;
import com.rv.helpdeskmonolith.service.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns service exceptions into a message for the user. */
@ControllerAdvice
public class WebExceptionHandler {

    private static final Pattern TICKET_PATH = Pattern.compile("^/tickets/(\\d+)(/.*)?$");

    /** A broken rule: go back to the page the user came from and show the message. */
    @ExceptionHandler(BusinessRuleException.class)
    public String businessRule(BusinessRuleException e, HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", e.getMessage());
        return "redirect:" + pageFor(request.getRequestURI());
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NotFoundException e, Model model) {
        model.addAttribute("message", e.getMessage());
        return "error";
    }

    @ExceptionHandler(NoActingUserException.class)
    public String noActingUser() {
        return "redirect:/";
    }

    /** /tickets/42/close -> /tickets/42, anything else -> home page. */
    static String pageFor(String requestUri) {
        Matcher matcher = TICKET_PATH.matcher(requestUri);
        return matcher.matches() ? "/tickets/" + matcher.group(1) : "/";
    }
}
