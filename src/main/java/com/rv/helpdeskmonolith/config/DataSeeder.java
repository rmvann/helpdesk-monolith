package com.rv.helpdeskmonolith.config;

import com.rv.helpdeskmonolith.domain.Category;
import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.Notification;
import com.rv.helpdeskmonolith.domain.Role;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.CommentRepository;
import com.rv.helpdeskmonolith.repository.NotificationRepository;
import com.rv.helpdeskmonolith.repository.TicketRepository;
import com.rv.helpdeskmonolith.repository.UserRepository;
import com.rv.helpdeskmonolith.service.TicketFactory;
import com.rv.helpdeskmonolith.service.escalation.EscalationHandler;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** Fills the in-memory database with sample users and tickets on startup (NFR-3). */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final CommentRepository commentRepository;
    private final NotificationRepository notificationRepository;
    private final TicketFactory ticketFactory;
    private final EscalationHandler escalationChain;
    private final Clock clock;

    public DataSeeder(UserRepository userRepository, TicketRepository ticketRepository,
                      CommentRepository commentRepository, NotificationRepository notificationRepository,
                      TicketFactory ticketFactory, EscalationHandler escalationChain, Clock clock) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.notificationRepository = notificationRepository;
        this.ticketFactory = ticketFactory;
        this.escalationChain = escalationChain;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User alice = user("Alice", Role.CUSTOMER, null);
        User bob = user("Bob", Role.CUSTOMER, null);
        User carol = user("Carol", Role.CUSTOMER, null);
        User dan = user("Dan", Role.TIER1, null);
        user("Eve", Role.TIER1, null);
        user("Frank", Role.TIER2, Department.BILLING);
        User grace = user("Grace", Role.TIER2, Department.TECHNICAL);
        user("Hank", Role.TIER2, Department.ACCOUNT);
        user("Maria", Role.MANAGER, null);

        LocalDateTime now = LocalDateTime.now(clock);

        // Tier 1, waiting for an agent
        ticket(alice, "Can't log in", Category.ACCOUNT,
                "I get 'invalid password' even after resetting it.", now.minusHours(5));
        ticket(bob, "App crashes on startup", Category.TECHNICAL,
                "The desktop app closes right after the splash screen.", now.minusHours(3));

        // Tier 1, claimed by Dan and waiting for Alice
        Ticket chargedTwice = ticket(alice, "Charged twice this month", Category.BILLING,
                "My card was charged twice on the 1st.", now.minusHours(26));
        chargedTwice.agentCommented(dan);
        ticketRepository.save(chargedTwice);
        comment(chargedTwice, dan, "Sorry about that! Can you send the last 4 digits of the card?", now.minusHours(25));
        notification(alice, chargedTwice, "Dan commented on ticket #" + chargedTwice.getId(), now.minusHours(25));

        // Tier 2 Billing, unassigned
        Ticket refund = ticket(bob, "Refund not received", Category.BILLING,
                "I was promised a refund two weeks ago.", now.minusDays(2));
        escalationChain.escalate(refund);
        ticketRepository.save(refund);

        // Tier 2 Account, unassigned
        Ticket twoFactor = ticket(bob, "Two-factor codes not arriving", Category.ACCOUNT,
                "SMS codes never arrive on my phone.", now.minusHours(30));
        escalationChain.escalate(twoFactor);
        ticketRepository.save(twoFactor);

        // Tier 2 Technical, claimed by Grace; Carol replied, so it waits for Grace
        Ticket vpn = ticket(carol, "VPN keeps disconnecting", Category.TECHNICAL,
                "The VPN drops every 10 minutes.", now.minusDays(1));
        escalationChain.escalate(vpn);
        vpn.agentCommented(grace);
        comment(vpn, grace, "Which VPN client version are you using?", now.minusHours(20));
        vpn.customerCommented();
        comment(vpn, carol, "Version 4.2 on Windows 11.", now.minusHours(18));
        ticketRepository.save(vpn);
        notification(carol, vpn, "Grace commented on ticket #" + vpn.getId(), now.minusHours(20)).markRead();
        notification(grace, vpn, "Carol commented on ticket #" + vpn.getId(), now.minusHours(18));

        // Escalated all the way to the Manager (critical)
        Ticket locked = ticket(carol, "Account locked after password reset", Category.ACCOUNT,
                "Locked out of the admin account before payroll runs.", now.minusHours(10));
        escalationChain.escalate(locked);
        escalationChain.escalate(locked);
        ticketRepository.save(locked);

        // Closed
        Ticket address = ticket(alice, "Update billing address", Category.BILLING,
                "Please change my billing address.", now.minusDays(4));
        address.agentCommented(dan);
        comment(address, dan, "Done, your address has been updated.", now.minusDays(4).plusHours(1));
        address.close();
        ticketRepository.save(address);
    }

    private User user(String name, Role role, Department department) {
        return userRepository.save(new User(name, role, department));
    }

    private Ticket ticket(User customer, String title, Category category, String description, LocalDateTime createdAt) {
        return ticketRepository.save(ticketFactory.createAt(customer, title, category, description, createdAt));
    }

    private void comment(Ticket ticket, User author, String text, LocalDateTime createdAt) {
        commentRepository.save(new Comment(ticket, author, text, createdAt));
    }

    private Notification notification(User recipient, Ticket ticket, String message, LocalDateTime createdAt) {
        return notificationRepository.save(new Notification(recipient, ticket, message, createdAt));
    }
}
