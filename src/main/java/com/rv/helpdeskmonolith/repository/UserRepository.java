package com.rv.helpdeskmonolith.repository;

import com.rv.helpdeskmonolith.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// PATTERN: Repository — keeps database code out of business logic and allows mocking in tests
public interface UserRepository extends JpaRepository<User, Long> {

    List<User> findAllByOrderByIdAsc();

    Optional<User> findByName(String name);
}
