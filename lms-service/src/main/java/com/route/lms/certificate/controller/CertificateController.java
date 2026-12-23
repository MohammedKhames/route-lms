package com.route.lms.certificate.controller;

import com.route.lms.certificate.dto.CertificateVerificationResponse;
import com.route.lms.certificate.service.CertificateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certificateService;

    @GetMapping("/verify/{code}")
    public CertificateVerificationResponse verify(@PathVariable String code) {
        return certificateService.verify(code);
    }
}