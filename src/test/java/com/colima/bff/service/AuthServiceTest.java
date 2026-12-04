package com.colima.bff.service;

import com.colima.bff.exception.InvalidCredentialsException;
import com.colima.bff.model.LoginRequest;
import com.colima.bff.model.LoginResponse;
import com.colima.bff.model.UserAccount;
import com.colima.bff.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

class AuthServiceTest {

    private static final UserAccount ACCOUNT = new UserAccount(1, "a@demo.test", "hash", "Ana", "Owner");

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final UserTokenIssuer tokens = mock(UserTokenIssuer.class);
    private AuthService service;

    @BeforeEach
    void createService() {
        given(passwords.encode(any())).willReturn("unknown-hash");
        service = new AuthService(users, passwords, tokens);
    }

    // Valid credentials return a token and the profile
    @Test
    void returnsATokenForValidCredentials() {
        given(users.findActiveByEmail("a@demo.test")).willReturn(Optional.of(ACCOUNT));
        given(users.findActiveStores(1)).willReturn(List.of());
        given(passwords.matches("secret", "hash")).willReturn(true);
        given(tokens.issue(any())).willReturn("token");
        given(tokens.lifetimeSeconds()).willReturn(3600L);

        LoginResponse response = service.login(new LoginRequest("a@demo.test", "secret"));

        assertThat(response.accessToken()).isEqualTo("token");
        assertThat(response.expiresIn()).isEqualTo(3600);
        assertThat(response.user().fullName()).isEqualTo("Ana");
    }

    // A wrong password issues no token
    @Test
    void rejectsAWrongPassword() {
        given(users.findActiveByEmail("a@demo.test")).willReturn(Optional.of(ACCOUNT));

        assertThatThrownBy(() -> service.login(new LoginRequest("a@demo.test", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);

        then(tokens).shouldHaveNoInteractions();
    }

    // Unknown emails still compare a hash, so they take the same time
    @Test
    void comparesAHashForUnknownEmails() {
        given(users.findActiveByEmail("x@demo.test")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("x@demo.test", "secret")))
                .isInstanceOf(InvalidCredentialsException.class);

        then(passwords).should().matches("secret", "unknown-hash");
    }
}
