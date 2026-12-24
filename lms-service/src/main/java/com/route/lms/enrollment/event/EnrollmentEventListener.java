package com.route.lms.enrollment.event;

import com.route.lms.common.notification.NotificationClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class EnrollmentEventListener {

    private final NotificationClient notificationClient;

    @TransactionalEventListener
    public void onEnrollmentConfirmed(EnrollmentConfirmed event) {
        log.info("Welcome {}! You are now enrolled in '{}' ({}).",
                event.studentName(), event.courseTitle(), event.cohortName());
        notificationClient.enrollmentConfirmed(event.studentId(), event.courseTitle(), event.cohortName());
    }
}