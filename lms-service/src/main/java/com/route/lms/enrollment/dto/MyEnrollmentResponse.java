package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;

public record MyEnrollmentResponse(
        Long enrollmentId,
        Long cohortId,
        String courseTitle,
        String cohortName,
        EnrollmentStatus status,
        int progressPercentage,
        BigDecimal finalGrade
) {
}