package com.colima.bff.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

import java.time.Duration;

@ConfigurationProperties("bff.auth")
public record UserTokenProperties(
        String issuer, String audience, Duration lifetime, Resource privateKey, Resource publicKey) {
}
