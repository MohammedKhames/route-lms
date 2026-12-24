package com.route.notification.dto;

import com.route.notification.event.NotificationEvent;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record InternalNotificationRequest(
        @NotNull Long userId,
        @NotNull @Valid NotificationEvent event
) {
}