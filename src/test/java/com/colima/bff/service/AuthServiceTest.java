package com.colima.bff.service;

import com.colima.bff.client.AuthClient;
import com.colima.bff.exception.InvalidCredentialsException;
import com.colima.bff.exception.LoginUnavailableException;
import com.colima.bff.model.AuthToken;
import com.colima.bff.model.LoginRequest;
import com.colima.bff.model.LoginResponse;
import com.colima.bff.model.UserAccount;
import com.colima.bff.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

class AuthServiceTest {

    private static final LoginRequest REQUEST = new LoginRequest("a@demo.test", "secret");
    private static final UUID IDENTITY = UUID.randomUUID();

    private final AuthClient auth = mock(AuthClient.class);
    private final UserRepository users = mock(UserRepository.class);
    private final AuthService service = new AuthService(auth, users);

    // The token of b2b-auth is returned with the local profile
    @Test
    void returnsTheTokenAndTheProfile() {
        given(auth.userToken(REQUEST)).willReturn(new AuthToken("token", 3600, IDENTITY));
        given(users.findActiveByIdentity(IDENTITY))
                .willReturn(Optional.of(new UserAccount(1, "a@demo.test", "Ana", "Owner")));
        given(users.findActiveStores(1)).willReturn(List.of());

        LoginResponse response = service.login(REQUEST);

        assertThat(response.accessToken()).isEqualTo("token");
        assertThat(response.expiresIn()).isEqualTo(3600);
        assertThat(response.user().fullName()).isEqualTo("Ana");
    }

    // An account without an active local profile cannot enter
    @Test
    void rejectsAnAccountWithoutProfile() {
        given(auth.userToken(REQUEST)).willReturn(new AuthToken("token", 3600, IDENTITY));
        given(users.findActiveByIdentity(IDENTITY)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(REQUEST)).isInstanceOf(InvalidCredentialsException.class);
    }

    // Only invalid_credentials is the user's fault
    @ParameterizedTest
    @CsvSource({"invalid_credentials, true", "invalid_client, false"})
    void tellsBadCredentialsFromABadClient(String error, boolean usersFault) {
        given(auth.userToken(REQUEST)).willThrow(HttpClientErrorException.create(HttpStatus.UNAUTHORIZED,
                "Unauthorized", HttpHeaders.EMPTY, "{\"error\":\"%s\"}".formatted(error).getBytes(),
                StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.login(REQUEST))
                .isInstanceOf(usersFault ? InvalidCredentialsException.class : LoginUnavailableException.class);

        then(users).shouldHaveNoInteractions();
    }

    // A silent b2b-auth is reported as unavailable
    @Test
    void reportsAnUnavailableAuthService() {
        given(auth.userToken(REQUEST)).willThrow(new ResourceAccessException("timeout"));

        assertThatThrownBy(() -> service.login(REQUEST)).isInstanceOf(LoginUnavailableException.class);
    }
}
