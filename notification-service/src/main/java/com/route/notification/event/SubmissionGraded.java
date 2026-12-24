package com.route.notification.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SubmissionGraded(
        @NotBlank String assignmentTitle,
        @NotNull BigDecimal finalScore
) implements NotificationEvent {
}