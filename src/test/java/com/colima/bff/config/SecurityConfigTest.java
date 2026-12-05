package com.colima.bff.config;

import com.colima.bff.TestAuth;
import com.colima.bff.TestSigningKeys;
import com.colima.bff.TestcontainersConfiguration;
import com.colima.bff.service.ServiceTokenIssuer;
import com.nimbusds.jwt.JWTClaimsSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestSigningKeys.class, TestAuth.class})
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ServiceTokenIssuer serviceTokens;

    @Test
    void requiresAToken() throws Exception {
        mvc.perform(get("/api/v1/anything")).andExpect(status().isUnauthorized());
    }

    // An unknown path answers 404 only once the token is accepted
    @Test
    void acceptsAUserToken() throws Exception {
        call(TestAuth.sign(TestAuth.userClaims(TestAuth.MARIA).build()))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsServiceTokensFromTheWeb() throws Exception {
        call(serviceTokens.issue("b2b-pim", "catalog:read")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "other-app"})
    void rejectsUserTokensForAnotherAudience(String audience) throws Exception {
        JWTClaimsSet.Builder claims = TestAuth.userClaims(TestAuth.MARIA)
                .audience(audience.isEmpty() ? null : audience);

        call(TestAuth.sign(claims.build())).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUserTokensFromAnotherIssuerOrWithoutExpiration() throws Exception {
        call(TestAuth.sign(TestAuth.userClaims(TestAuth.MARIA).issuer("b2b-bff").build()))
                .andExpect(status().isUnauthorized());
        call(TestAuth.sign(TestAuth.userClaims(TestAuth.MARIA).expirationTime(null).build()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publishesTheApiDocs() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    private ResultActions call(String token) throws Exception {
        return mvc.perform(get("/api/v1/anything").header("Authorization", "Bearer " + token));
    }
}
