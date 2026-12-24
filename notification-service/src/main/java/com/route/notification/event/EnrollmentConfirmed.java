package com.route.notification.event;

import jakarta.validation.constraints.NotBlank;

public record EnrollmentConfirmed(
        @NotBlank String courseTitle,
        @NotBlank String cohortName
) implements NotificationEvent {
}