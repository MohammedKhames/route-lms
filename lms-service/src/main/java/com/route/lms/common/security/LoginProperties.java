package com.route.lms.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.login")
public record LoginProperties(
        int maxAttempts,
        Duration lockDuration
) {
}