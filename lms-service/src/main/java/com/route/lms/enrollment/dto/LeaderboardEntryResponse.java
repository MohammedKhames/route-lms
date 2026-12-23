package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;

public record LeaderboardEntryResponse(
        int rank,
        Long studentId,
        String studentName,
        BigDecimal finalGrade,
        EnrollmentStatus status
) {
}