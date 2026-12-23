package com.route.lms.enrollment.event;

public record EnrollmentConfirmed(
        Long enrollmentId,
        Long studentId,
        String studentName,
        String courseTitle,
        String cohortName
) {
}