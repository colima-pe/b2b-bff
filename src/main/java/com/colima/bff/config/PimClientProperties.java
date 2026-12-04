package com.colima.bff.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("bff.clients.pim")
record PimClientProperties(
        String baseUrl, String audience, String scope, Duration connectTimeout, Duration readTimeout) {
}
