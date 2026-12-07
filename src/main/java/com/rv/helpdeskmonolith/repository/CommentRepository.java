package com.rv.helpdeskmonolith.repository;

import com.rv.helpdeskmonolith.domain.Comment;
import com.rv.helpdeskmonolith.domain.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// PATTERN: Repository — keeps database code out of business logic and allows mocking in tests
public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByTicketOrderByCreatedAtAscIdAsc(Ticket ticket);

    Optional<Comment> findFirstByTicketOrderByCreatedAtDescIdDesc(Ticket ticket);
}
