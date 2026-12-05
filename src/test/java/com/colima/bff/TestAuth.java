package com.colima.bff;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

// Fake b2b-auth: signs in the active demo accounts with password colima-demo
@TestConfiguration(proxyBeanMethods = false)
public class TestAuth {

    public static final String SECRET = "test-secret";
    public static final String PEPITO = "00000000-0000-4000-8000-000000000001";
    public static final String MARIA = "00000000-0000-4000-8000-000000000002";

    public static final KeyPair KEYS = newKeyPair();

    public static final WireMockServer SERVER = start();

    @Bean
    static DynamicPropertyRegistrar authServer() {
        return registry -> {
            registry.add("AUTH_BASE_URL", SERVER::baseUrl);
            registry.add("B2B_BFF_CLIENT_SECRET", () -> SECRET);
        };
    }

    public static String sign(JWTClaimsSet claims) {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        try {
            jwt.sign(new RSASSASigner(KEYS.getPrivate()));
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
        return jwt.serialize();
    }

    public static JWTClaimsSet.Builder userClaims(String subject) {
        return new JWTClaimsSet.Builder()
                .issuer("b2b-auth")
                .audience("b2b-bff")
                .subject(subject)
                .expirationTime(Date.from(Instant.now().plusSeconds(3600)));
    }

    private static KeyPair newKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // Service tokens name their audience, so tests can tell them apart
    private static void stubServiceTokens(WireMockServer server) {
        Map.of("b2b-pim", "catalog:read", "b2b-oms", "orders:read",
                "b2b-cct", "notifications:read notifications:write").forEach((audience, scope) ->
                server.stubFor(post(urlPathEqualTo("/oauth/token"))
                        .withFormParam("grant_type", equalTo("client_credentials"))
                        .withFormParam("client_id", equalTo("b2b-bff"))
                        .withFormParam("client_secret", equalTo(SECRET))
                        .withFormParam("audience", equalTo(audience))
                        .withFormParam("scope", equalTo(scope))
                        .willReturn(okJson(("{\"access_token\":\"token-for-%s\",\"token_type\":\"Bearer\","
                                + "\"expires_in\":120,\"scope\":\"%s\"}").formatted(audience, scope)))));
    }

    private static WireMockServer start() {
        WireMockServer server = new WireMockServer(wireMockConfig().dynamicPort());
        server.start();
        stubServiceTokens(server);
        RSAKey key = new RSAKey.Builder((RSAPublicKey) KEYS.getPublic()).keyUse(KeyUse.SIGNATURE).build();
        server.stubFor(get(urlPathEqualTo("/.well-known/jwks.json"))
                .willReturn(okJson(new JWKSet(key).toString())));
        server.stubFor(post(urlPathEqualTo("/users/token")).atPriority(10)
                .willReturn(okJson("{\"error\":\"invalid_credentials\",\"error_description\":\"Invalid\"}")
                        .withStatus(401)));
        Map.of("(?i)pepito@demo.test", PEPITO, "(?i)maria@demo.test", MARIA).forEach((email, subject) ->
                server.stubFor(post(urlPathEqualTo("/users/token")).atPriority(1)
                        .withBasicAuth("b2b-bff", SECRET)
                        .withRequestBody(matchingJsonPath("$.email", com.github.tomakehurst.wiremock.client.WireMock.matching(email)))
                        .withRequestBody(matchingJsonPath("$.password", equalTo("colima-demo")))
                        .willReturn(okJson(("{\"access_token\":\"%s\",\"token_type\":\"Bearer\","
                                + "\"expires_in\":3600,\"subject\":\"%s\"}")
                                .formatted(sign(userClaims(subject).build()), subject)))));
        return server;
    }
}
