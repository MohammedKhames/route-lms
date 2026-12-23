package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RosterEntryResponse(
        Long enrollmentId,
        Long studentId,
        String studentName,
        String studentEmail,
        EnrollmentStatus status,
        LocalDateTime enrolledAt,
        BigDecimal finalGrade
) {

    public static RosterEntryResponse from(Enrollment enrollment) {
        return new RosterEntryResponse(
                enrollment.getId(),
                enrollment.getStudent().getId(),
                enrollment.getStudent().getFullName(),
                enrollment.getStudent().getEmail(),
                enrollment.getStatus(),
                enrollment.getEnrolledAt(),
                enrollment.getFinalGrade()
        );
    }
}