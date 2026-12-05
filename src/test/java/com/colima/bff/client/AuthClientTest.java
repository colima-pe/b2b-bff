package com.colima.bff.client;

import com.colima.bff.TestAuth;
import com.colima.bff.TestContracts;
import com.colima.bff.TestcontainersConfiguration;
import com.colima.bff.model.AuthToken;
import com.colima.bff.model.LoginRequest;
import com.colima.bff.service.ServiceTokenProvider;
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
@Import({TestcontainersConfiguration.class, TestAuth.class})
@SpringBootTest
class AuthClientTest {

    @Autowired
    AuthClient auth;

    @Autowired
    ServiceTokenProvider tokens;

    @Test
    void asksForServiceTokensAsTheContractSays() {
        String token = tokens.token("b2b-oms", "orders:read");

        assertThat(token).isEqualTo("token-for-b2b-oms");
        TestContracts.assertLastExchangeMatchesAuthContract(TestAuth.SERVER, "contracts/auth-token.yaml");
    }

    // What the client sends and the fake answers must both follow the contract of b2b-auth
    @Test
    void exchangesCredentialsAsTheContractSays() {
        AuthToken token = auth.userToken(new LoginRequest("maria@demo.test", "colima-demo"));
        TestContracts.assertLastExchangeMatchesAuthContract(TestAuth.SERVER, "contracts/auth-login.yaml");

        assertThat(token.subject()).isEqualTo(UUID.fromString(TestAuth.MARIA));
        assertThat(token.expiresIn()).isEqualTo(3600);
        assertThatThrownBy(() -> auth.userToken(new LoginRequest("maria@demo.test", "wrong")))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
        TestContracts.assertLastExchangeMatchesAuthContract(TestAuth.SERVER, "contracts/auth-login.yaml");
    }
}
