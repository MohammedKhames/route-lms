package com.route.lms.common.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.notification")
public record NotificationProperties(
        String baseUrl,
        Duration timeout,
        int maxConcurrent
) {
}