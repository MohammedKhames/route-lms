package com.route.lms.certificate.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class CertificateEventListener {

    @TransactionalEventListener
    public void onCertificateIssued(CertificateIssued event) {
        log.info("Certificate {} issued to {} for '{}' with grade {}",
                event.verificationCode(), event.studentName(), event.courseTitle(), event.finalGrade());
    }
}