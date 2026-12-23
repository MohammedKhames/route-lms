package com.route.lms.certificate.service;

import com.route.lms.certificate.dto.CertificateVerificationResponse;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.common.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CertificateService {

    private final CertificateRepository certificateRepository;

    @Transactional(readOnly = true)
    public CertificateVerificationResponse verify(String code) {
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        return certificateRepository.findByCodeWithDetails(normalized)
                .map(CertificateVerificationResponse::from)
                .orElseThrow(() -> new NotFoundException("Certificate not found"));
    }
}