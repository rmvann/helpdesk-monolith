package com.rv.helpdeskmonolith.web;

import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.service.CommentService;
import com.rv.helpdeskmonolith.service.TicketService;
import com.rv.helpdeskmonolith.web.form.CategoryForm;
import com.rv.helpdeskmonolith.web.form.CommentForm;
import com.rv.helpdeskmonolith.web.form.NewTicketForm;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Ticket pages and actions (UC-2 to UC-9). Rules live in the services; this class only handles web requests. */
@Controller
@RequestMapping("/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final CommentService commentService;
    private final ActingUserSession actingUserSession;

    public TicketController(TicketService ticketService, CommentService commentService,
                            ActingUserSession actingUserSession) {
        this.ticketService = ticketService;
        this.commentService = commentService;
        this.actingUserSession = actingUserSession;
    }

    @ModelAttribute("categories")
    public Category[] categories() {
        return Category.values();
    }

    // ---- UC-2 Create a ticket ----

    @GetMapping("/new")
    public String newTicketForm(HttpSession session, Model model) {
        actingUserSession.require(session);
        model.addAttribute("form", NewTicketForm.empty());
        return "ticket-new";
    }

    @PostMapping
    public String createTicket(@Valid @ModelAttribute("form") NewTicketForm form, BindingResult result,
                               HttpSession session, RedirectAttributes redirectAttributes) {
        User customer = actingUserSession.require(session);
        if (result.hasErrors()) {
            return "ticket-new";
        }
        Ticket ticket = ticketService.createTicket(customer, form.title(), form.category(), form.description());
        redirectAttributes.addFlashAttribute("success", "Ticket #" + ticket.getId() + " created.");
        return "redirect:/";
    }

    // ---- UC-3 View a ticket ----

    @GetMapping("/{id}")
    public String viewTicket(@PathVariable Long id, HttpSession session, Model model) {
        User user = actingUserSession.require(session);
        Ticket ticket = ticketService.getTicketForUser(id, user);
        model.addAttribute("ticket", ticket);
        model.addAttribute("comments", commentService.commentsFor(ticket));
        model.addAttribute("actions", ticketService.actionsFor(ticket, user));
        model.addAttribute("canUndo", commentService.canUndo(ticket, user));
        return "ticket-detail";
    }

    // ---- UC-4 Comment, UC-9 Undo ----

    @PostMapping("/{id}/comments")
    public String addComment(@PathVariable Long id, @Valid CommentForm form, BindingResult result,
                             HttpSession session, RedirectAttributes redirectAttributes) {
        User user = actingUserSession.require(session);
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", "Comment cannot be empty.");
        } else {
            commentService.addComment(id, user, form.text());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/comments/undo")
    public String undoComment(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        commentService.undoLastComment(id, actingUserSession.require(session));
        redirectAttributes.addFlashAttribute("success", "Your last comment was undone.");
        return "redirect:/tickets/" + id;
    }

    // ---- UC-5 Unassign ----

    @PostMapping("/{id}/unassign")
    public String unassign(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        ticketService.unassign(id, actingUserSession.require(session));
        redirectAttributes.addFlashAttribute("success", "You are no longer assigned to ticket #" + id + ".");
        return "redirect:/";
    }

    // ---- UC-6 Change category and escalate ----

    @PostMapping("/{id}/category")
    public String changeCategory(@PathVariable Long id, @Valid CategoryForm form, BindingResult result,
                                 HttpSession session, RedirectAttributes redirectAttributes) {
        User agent = actingUserSession.require(session);
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", "Choose a category.");
        } else {
            ticketService.changeCategory(id, agent, form.category());
            redirectAttributes.addFlashAttribute("success", "Category changed to " + form.category().getLabel() + ".");
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/escalate")
    public String escalate(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        Ticket ticket = ticketService.escalate(id, actingUserSession.require(session));
        redirectAttributes.addFlashAttribute("success",
                "Ticket #" + id + " escalated to " + ticket.getLevel().getLabel() + ".");
        return "redirect:/";
    }

    // ---- UC-7 Close, UC-8 Cancel ----

    @PostMapping("/{id}/close")
    public String close(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        ticketService.close(id, actingUserSession.require(session));
        redirectAttributes.addFlashAttribute("success", "Ticket #" + id + " closed.");
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        ticketService.cancel(id, actingUserSession.require(session));
        redirectAttributes.addFlashAttribute("success", "Ticket #" + id + " cancelled.");
        return "redirect:/";
    }
}
