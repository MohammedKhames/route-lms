package com.route.lms.certificate.event;

import java.math.BigDecimal;

public record CertificateIssued(
        Long certificateId,
        Long studentId,
        String studentName,
        String courseTitle,
        String verificationCode,
        BigDecimal finalGrade
) {
}