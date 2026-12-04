package com.colima.bff.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

import java.time.Duration;

@ConfigurationProperties("bff.tokens")
public record TokenProperties(String issuer, Duration lifetime, Resource privateKey) {
}
