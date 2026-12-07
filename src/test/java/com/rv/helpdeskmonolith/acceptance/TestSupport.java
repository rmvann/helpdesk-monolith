package com.rv.helpdeskmonolith.acceptance;

import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.TicketRepository;
import com.rv.helpdeskmonolith.repository.UserRepository;
import org.springframework.stereotype.Component;

/** Small lookups used by several step classes. */
@Component
public class TestSupport {

    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;

    public TestSupport(UserRepository userRepository, TicketRepository ticketRepository) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
    }

    public User user(String name) {
        return userRepository.findByName(name)
                .orElseThrow(() -> new IllegalArgumentException("No sample user named " + name));
    }

    public Ticket ticket(Long id) {
        return ticketRepository.findById(id).orElseThrow();
    }
}
