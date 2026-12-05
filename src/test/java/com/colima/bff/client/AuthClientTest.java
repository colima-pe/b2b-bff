package com.colima.bff.client;

import com.colima.bff.TestAuth;
import com.colima.bff.TestContracts;
import com.colima.bff.TestSigningKeys;
import com.colima.bff.TestcontainersConfiguration;
import com.colima.bff.model.AuthToken;
import com.colima.bff.model.LoginRequest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.HttpClientErrorException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestSigningKeys.class, TestAuth.class})
@SpringBootTest
class AuthClientTest {

    @Autowired
    AuthClient auth;

    // What the client sends and the fake answers must both follow the contract of b2b-auth
    @Test
    void exchangesCredentialsAsTheContractSays() {
        AuthToken token = auth.userToken(new LoginRequest("maria@demo.test", "colima-demo"));
        TestContracts.assertLastExchangeMatchesAuthContract(TestAuth.SERVER);

        assertThat(token.subject()).isEqualTo(UUID.fromString(TestAuth.MARIA));
        assertThat(token.expiresIn()).isEqualTo(3600);
        assertThatThrownBy(() -> auth.userToken(new LoginRequest("maria@demo.test", "wrong")))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
        TestContracts.assertLastExchangeMatchesAuthContract(TestAuth.SERVER);
    }
}
