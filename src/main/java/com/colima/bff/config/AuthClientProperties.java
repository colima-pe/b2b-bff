package com.colima.bff.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// issuer and audience are what a user token must carry
@ConfigurationProperties("bff.clients.auth")
public record AuthClientProperties(
        String baseUrl, String clientId, String clientSecret, String issuer, String audience,
        Duration connectTimeout, Duration readTimeout) {

    // Keeps the secret out of logs
    @Override
    public String toString() {
        return "AuthClientProperties[baseUrl=" + baseUrl + ", clientId=" + clientId + "]";
    }
}
