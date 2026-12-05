package com.colima.bff.service;

import com.colima.bff.exception.StoreAccessDeniedException;
import com.colima.bff.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

class UserServiceTest {

    private static final UUID IDENTITY = UUID.randomUUID();

    private final UserRepository users = mock(UserRepository.class);
    private final UserService service = new UserService(users);

    // The account of the token maps to our user
    @Test
    void findsTheUserOfAnAccount() {
        given(users.findActiveId(IDENTITY)).willReturn(Optional.of(7L));

        long id = service.activeUserId(IDENTITY.toString());

        assertThat(id).isEqualTo(7);
    }

    // Accounts without an active user get no data
    @Test
    void deniesAnUnknownAccount() {
        given(users.findActiveId(IDENTITY)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.activeUserId(IDENTITY.toString()))
                .isInstanceOf(StoreAccessDeniedException.class);
    }
}
