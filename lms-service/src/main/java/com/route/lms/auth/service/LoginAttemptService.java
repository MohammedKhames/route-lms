package com.route.lms.auth.service;

import com.route.lms.common.exception.TooManyRequestsException;
import com.route.lms.common.security.LoginProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final LoginProperties properties;
    private final ConcurrentMap<String, Attempt> attempts = new ConcurrentHashMap<>();

    private record Attempt(int count, Instant windowStart) {
    }

    public void checkNotBlocked(String email) {
        Attempt attempt = attempts.get(email);
        if (attempt == null) {
            return;
        }
        if (isExpired(attempt)) {
            attempts.remove(email, attempt);
            return;
        }
        if (attempt.count() >= properties.maxAttempts()) {
            throw new TooManyRequestsException("Too many failed login attempts. Try again later.");
        }
    }

    public void loginFailed(String email) {
        attempts.compute(email, (key, current) -> {
            if (current == null || isExpired(current)) {
                return new Attempt(1, Instant.now());
            }
            return new Attempt(current.count() + 1, current.windowStart());
        });
    }

    public void loginSucceeded(String email) {
        attempts.remove(email);
    }

    private boolean isExpired(Attempt attempt) {
        return Instant.now().isAfter(attempt.windowStart().plus(properties.lockDuration()));
    }
}