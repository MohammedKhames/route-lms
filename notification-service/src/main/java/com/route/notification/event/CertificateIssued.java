package com.route.notification.event;

import jakarta.validation.constraints.NotBlank;

public record CertificateIssued(
        @NotBlank String courseTitle,
        @NotBlank String verificationCode
) implements NotificationEvent {
}