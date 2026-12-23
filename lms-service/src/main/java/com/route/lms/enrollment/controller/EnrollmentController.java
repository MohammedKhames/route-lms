package com.route.lms.enrollment.controller;

import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.service.EnrollmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PostMapping("/cohorts/{id}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public EnrollmentResponse enroll(@PathVariable Long id,
                                     @AuthenticationPrincipal AuthUser currentUser) {
        return enrollmentService.enroll(id, currentUser);
    }
}