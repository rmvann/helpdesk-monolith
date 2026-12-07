package com.rv.helpdeskmonolith.service.sorting;

import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** Picks the sorting strategy an agent asked for, falling back to the configured default. */
@Component
public class TicketSorter {

    private final List<TicketSortStrategy> strategies;
    private final String defaultKey;

    public TicketSorter(List<TicketSortStrategy> strategies,
                        @Value("${helpdesk.sort.default:oldest}") String defaultKey) {
        this.strategies = List.copyOf(strategies);
        this.defaultKey = defaultKey;
    }

    /** The strategies this user may choose from. */
    public List<TicketSortStrategy> strategiesFor(User user) {
        return strategies.stream()
                .filter(strategy -> !strategy.managerOnly() || user.isManager())
                .toList();
    }

    /** The strategy for the given key, or the default if the key is unknown or not allowed for this user. */
    public TicketSortStrategy resolve(String key, User user) {
        List<TicketSortStrategy> allowed = strategiesFor(user);
        return findByKey(allowed, key)
                .or(() -> findByKey(allowed, defaultKey))
                .orElse(allowed.getFirst());
    }

    public List<Ticket> sort(List<Ticket> tickets, String key, User user) {
        return resolve(key, user).apply(tickets);
    }

    private static Optional<TicketSortStrategy> findByKey(List<TicketSortStrategy> list, String key) {
        return list.stream().filter(strategy -> strategy.key().equals(key)).findFirst();
    }
}
