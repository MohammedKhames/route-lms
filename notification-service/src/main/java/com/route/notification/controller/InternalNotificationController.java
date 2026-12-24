package com.route.notification.controller;

import com.route.notification.dto.InternalNotificationRequest;
import com.route.notification.dto.NotificationResponse;
import com.route.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/notifications")
@RequiredArgsConstructor
public class InternalNotificationController {

    private final NotificationService notificationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationResponse receive(@Valid @RequestBody InternalNotificationRequest request) {
        return notificationService.create(request);
    }
}