package com.colima.bff.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("bff.clients.cct")
record CctClientProperties(
        String baseUrl, String audience, String scope, Duration connectTimeout, Duration readTimeout) {
}
