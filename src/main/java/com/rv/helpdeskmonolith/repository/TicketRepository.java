package com.rv.helpdeskmonolith.repository;

import com.rv.helpdeskmonolith.domain.Department;
import com.rv.helpdeskmonolith.domain.SupportLevel;
import com.rv.helpdeskmonolith.domain.Ticket;
import com.rv.helpdeskmonolith.domain.TicketStatus;
import com.rv.helpdeskmonolith.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// PATTERN: Repository — keeps database code out of business logic and allows mocking in tests
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByCustomerAndStatusNotOrderByCreatedAtDesc(User customer, TicketStatus status);

    List<Ticket> findByLevelAndAssignedAgentIsNullAndStatusNotOrderByCreatedAtAsc(
            SupportLevel level, TicketStatus status);

    List<Ticket> findByLevelAndDepartmentAndAssignedAgentIsNullAndStatusNotOrderByCreatedAtAsc(
            SupportLevel level, Department department, TicketStatus status);

    List<Ticket> findByAssignedAgentAndStatusNot(User agent, TicketStatus status);

    List<Ticket> findAllByOrderByCreatedAtAsc();
}
