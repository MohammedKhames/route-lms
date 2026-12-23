package com.route.lms.certificate.service;

import com.route.lms.certificate.repository.CertificateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class VerificationCodeGenerator {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int LENGTH = 8;

    private final SecureRandom random = new SecureRandom();
    private final CertificateRepository certificateRepository;

    /** Generates a code that is not used by any saved certificate nor by any code in {@code reserved}. */
    public String generateUnique(Set<String> reserved) {
        String code;
        do {
            code = randomCode();
        } while (reserved.contains(code) || certificateRepository.existsByVerificationCode(code));
        reserved.add(code);
        return code;
    }

    public String generateUnique() {
        return generateUnique(new HashSet<>());
    }

    private String randomCode() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}