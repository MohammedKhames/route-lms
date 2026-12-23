package com.route.lms.auth.service;

import com.route.lms.auth.dto.AuthResponse;
import com.route.lms.auth.dto.LoginRequest;
import com.route.lms.auth.dto.RegisterRequest;
import com.route.lms.common.security.JwtService;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import com.route.lms.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    public UserResponse register(RegisterRequest request) {
        return userService.createUser(request.fullName(), request.email(), request.password(),
                request.phone(), Role.STUDENT);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        loginAttemptService.checkNotBlocked(email);

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (AuthenticationException ex) {
            loginAttemptService.loginFailed(email);
            log.warn("Failed login attempt");
            throw ex;
        }

        loginAttemptService.loginSucceeded(email);

        User user = userRepository.findByEmail(email).orElseThrow();
        String token = jwtService.generateToken(user);
        log.info("User {} logged in", user.getId());

        return new AuthResponse(token, "Bearer", jwtService.getExpiresInSeconds());
    }
}