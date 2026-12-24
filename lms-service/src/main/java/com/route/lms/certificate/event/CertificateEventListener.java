package com.route.lms.certificate.event;

import com.route.lms.common.notification.NotificationClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class CertificateEventListener {

    private final NotificationClient notificationClient;

    @TransactionalEventListener
    public void onCertificateIssued(CertificateIssued event) {
        log.info("Certificate {} issued to {} for '{}' with grade {}",
                event.verificationCode(), event.studentName(), event.courseTitle(), event.finalGrade());
        notificationClient.certificateIssued(event.studentId(), event.courseTitle(), event.verificationCode());
    }
}