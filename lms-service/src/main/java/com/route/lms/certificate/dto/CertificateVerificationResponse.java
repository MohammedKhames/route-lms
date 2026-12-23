package com.route.lms.certificate.dto;

import com.route.lms.certificate.entity.Certificate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CertificateVerificationResponse(
        String verificationCode,
        String studentName,
        String courseTitle,
        BigDecimal finalGrade,
        LocalDateTime issuedAt
) {

    public static CertificateVerificationResponse from(Certificate certificate) {
        return new CertificateVerificationResponse(
                certificate.getVerificationCode(),
                certificate.getEnrollment().getStudent().getFullName(),
                certificate.getEnrollment().getCohort().getCourse().getTitle(),
                certificate.getFinalGrade(),
                certificate.getIssuedAt()
        );
    }
}