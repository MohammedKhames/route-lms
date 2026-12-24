package com.route.notification.controller;

import com.route.notification.dto.NotificationResponse;
import com.route.notification.dto.PageResponse;
import com.route.notification.dto.UnreadCountResponse;
import com.route.notification.security.AuthUser;
import com.route.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public PageResponse<NotificationResponse> myNotifications(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "false") boolean unreadOnly) {
        return notificationService.myNotifications(user.id(), page, size, unreadOnly);
    }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(@AuthenticationPrincipal AuthUser user) {
        return notificationService.unreadCount(user.id());
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse markAsRead(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return notificationService.markAsRead(id, user.id());
    }
}