package com.rv.helpdeskmonolith.service;

import com.rv.helpdeskmonolith.TestData;
import com.rv.helpdeskmonolith.domain.User;
import com.rv.helpdeskmonolith.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void findAllReturnsUsersInOrder() {
        User alice = TestData.customer("Alice");
        User dan = TestData.tier1("Dan");
        when(userRepository.findAllByOrderByIdAsc()).thenReturn(List.of(alice, dan));

        assertThat(userService.findAll()).containsExactly(alice, dan);
    }

    @Test
    void findAllReturnsEmptyListWhenNoUsers() {
        when(userRepository.findAllByOrderByIdAsc()).thenReturn(List.of());

        assertThat(userService.findAll()).isEmpty();
    }

    @Test
    void getByIdReturnsUser() {
        User alice = TestData.customer("Alice");
        when(userRepository.findById(alice.getId())).thenReturn(Optional.of(alice));

        assertThat(userService.getById(alice.getId())).isEqualTo(alice);
    }

    @Test
    void getByIdFailsForUnknownOrMissingId() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getById(99L)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> userService.getById(null)).isInstanceOf(NotFoundException.class);
    }
}
