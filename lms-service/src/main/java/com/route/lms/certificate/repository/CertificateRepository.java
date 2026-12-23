package com.route.lms.certificate.repository;

import com.route.lms.certificate.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    boolean existsByVerificationCode(String verificationCode);

    @Query("""
            SELECT c FROM Certificate c
            JOIN FETCH c.enrollment e
            JOIN FETCH e.student
            JOIN FETCH e.cohort co
            JOIN FETCH co.course
            WHERE c.verificationCode = :code
            """)
    Optional<Certificate> findByCodeWithDetails(@Param("code") String code);
}