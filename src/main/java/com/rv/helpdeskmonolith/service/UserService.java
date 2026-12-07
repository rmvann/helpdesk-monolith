package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Looks up the sample users that can be chosen as the acting user (UC-1). */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<User> findAll() {
        return userRepository.findAllByOrderByIdAsc();
    }

    public User getById(Long id) {
        if (id == null) {
            throw new NotFoundException("No user selected.");
        }
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User " + id + " not found."));
    }
}
