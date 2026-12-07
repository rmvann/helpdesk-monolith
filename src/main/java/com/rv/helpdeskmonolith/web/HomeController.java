package com.rv.helpdeskmonolith.web;

import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.service.TicketService;
import com.rv.helpdeskmonolith.service.sorting.TicketListType;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

/** The home page for the acting user's role (UC-1, UC-3). */
@Controller
public class HomeController {

    private final TicketService ticketService;
    private final ActingUserSession actingUserSession;

    public HomeController(TicketService ticketService, ActingUserSession actingUserSession) {
        this.ticketService = ticketService;
        this.actingUserSession = actingUserSession;
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) String activeSort,
                       @RequestParam(required = false) String sort,
                       @RequestParam(required = false) String allSort,
                       HttpSession session, Model model) {
        Optional<User> currentUser = actingUserSession.current(session);
        if (currentUser.isEmpty()) {
            return "home-select";
        }
        User user = currentUser.get();
        if (user.isCustomer()) {
            model.addAttribute("tickets", ticketService.activeTicketsForCustomer(user));
            return "customer-home";
        }

        model.addAttribute("activeTickets", ticketService.activeTicketsForAgent(user, activeSort));
        model.addAttribute("myTickets", ticketService.assignedTicketsForAgent(user, sort));
        model.addAttribute("activeSortOptions", ticketService.sortOptionsFor(user, TicketListType.ACTIVE));
        model.addAttribute("selectedActiveSort", ticketService.selectedSortKey(activeSort, user, TicketListType.ACTIVE));
        model.addAttribute("sortOptions", ticketService.sortOptionsFor(user, TicketListType.ASSIGNED));
        model.addAttribute("selectedSort", ticketService.selectedSortKey(sort, user, TicketListType.ASSIGNED));
        if (user.isManager()) {
            model.addAttribute("allTickets", ticketService.allTicketsForManager(user, allSort));
            model.addAttribute("allSortOptions", ticketService.sortOptionsFor(user, TicketListType.ALL));
            model.addAttribute("selectedAllSort", ticketService.selectedSortKey(allSort, user, TicketListType.ALL));
        }
        return "agent-home";
    }
}
