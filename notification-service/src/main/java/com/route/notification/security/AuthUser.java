package com.route.notification.security;

public record AuthUser(
        Long id,
        String email,
        String fullName,
        String role
) {
}