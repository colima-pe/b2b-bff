package com.colima.bff.controller;

import com.colima.bff.TestContracts;
import com.colima.bff.TestSigningKeys;
import com.colima.bff.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.crypto.RSASSAVerifier;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.security.interfaces.RSAPublicKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestSigningKeys.class})
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    private static final String CONTRACT = "contracts/bff-auth.yaml";

    @Autowired
    MockMvc mvc;

    @Test
    void returnsProfileAndStoresWithoutInternalData() throws Exception {
        login("PEPITO@demo.test", "colima-demo")
                .andExpect(status().isOk())
                .andExpect(TestContracts.matches(CONTRACT))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.user.jobTitle").value("Propietario"))
                .andExpect(jsonPath("$.user.stores[*].name", contains("Ferretería Pepito", "Ferretería Pepito Lima")))
                .andExpect(jsonPath("$.user.stores[0].siteId").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void signsUserClaims() throws Exception {
        String body = login("maria@demo.test", "colima-demo").andReturn().getResponse().getContentAsString();

        SignedJWT jwt = SignedJWT.parse(JsonPath.read(body, "$.accessToken"));
        JWTClaimsSet claims = jwt.getJWTClaimsSet();

        assertThat(jwt.verify(new RSASSAVerifier((RSAPublicKey) TestSigningKeys.USER_KEYS.getPublic()))).isTrue();
        assertThat(claims.getAudience()).containsExactly("app-web");
        assertThat(claims.getStringClaim("email")).isEqualTo("maria@demo.test");
        assertThat(claims.getStringClaim("jobTitle")).isEqualTo("Compradora");
        assertThat(claims.getListClaim("stores")).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"pepito@demo.test:wrong", "nobody@demo.test:colima-demo", "baja@demo.test:colima-demo"})
    void rejectsBadCredentialsWithTheSameAnswer(String credentials) throws Exception {
        String[] parts = credentials.split(":");
        login(parts[0], parts[1])
                .andExpect(status().isUnauthorized())
                .andExpect(TestContracts.matches(CONTRACT))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"email\":\"not-an-email\",\"password\":\"x\"}"})
    void rejectsInvalidBody(String body) throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    // BCrypt only reads 72 bytes, and these characters take two each
    @Test
    void rejectsALongMultibytePasswordAsBadCredentials() throws Exception {
        login("maria@demo.test", "ñ".repeat(72)).andExpect(status().isUnauthorized());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
    }
}
