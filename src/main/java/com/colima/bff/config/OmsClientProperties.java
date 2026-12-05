package com.colima.bff.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("bff.clients.oms")
record OmsClientProperties(
        String baseUrl, String audience, String scope, Duration connectTimeout, Duration readTimeout,
        String commandTopic, String replyTopic, Duration replyTimeout) {
}
