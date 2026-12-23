package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EnrollmentResponse(
        Long id,
        Long cohortId,
        String cohortName,
        String courseTitle,
        EnrollmentStatus status,
        LocalDateTime enrolledAt,
        BigDecimal finalGrade
) {

    public static EnrollmentResponse from(Enrollment enrollment) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getCohort().getId(),
                enrollment.getCohort().getName(),
                enrollment.getCohort().getCourse().getTitle(),
                enrollment.getStatus(),
                enrollment.getEnrolledAt(),
                enrollment.getFinalGrade()
        );
    }
}