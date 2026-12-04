package com.colima.bff.config;

import com.colima.bff.TestSigningKeys;
import com.colima.bff.TestcontainersConfiguration;
import com.colima.bff.model.User;
import com.colima.bff.service.ServiceTokenIssuer;
import com.colima.bff.service.UserTokenIssuer;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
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

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestSigningKeys.class})
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    UserTokenIssuer userTokens;

    @Autowired
    ServiceTokenIssuer serviceTokens;

    @Test
    void requiresAToken() throws Exception {
        mvc.perform(get("/api/v1/anything")).andExpect(status().isUnauthorized());
    }

    // An unknown path answers 404 only once the token is accepted
    @Test
    void acceptsAUserToken() throws Exception {
        call(userTokens.issue(new User(1, "a@demo.test", "Ana", "Owner", List.of())))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsServiceTokensFromTheWeb() throws Exception {
        call(serviceTokens.issue("b2b-pim", "catalog:read")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "other-app"})
    void rejectsUserTokensForAnotherAudience(String audience) throws Exception {
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer("b2b-bff")
                .expirationTime(Date.from(Instant.now().plusSeconds(60)));
        if (!audience.isEmpty()) {
            claims.audience(audience);
        }

        call(sign(claims.build())).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUserTokensWithoutExpiration() throws Exception {
        call(sign(new JWTClaimsSet.Builder().issuer("b2b-bff").audience("app-web").build()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publishesTheApiDocs() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    private static String sign(JWTClaimsSet claims) throws JOSEException {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner(TestSigningKeys.USER_KEYS.getPrivate()));
        return jwt.serialize();
    }

    private ResultActions call(String token) throws Exception {
        return mvc.perform(get("/api/v1/anything").header("Authorization", "Bearer " + token));
    }
}
