package com.route.lms.enrollment.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class EnrollmentEventListener {

    @TransactionalEventListener
    public void onEnrollmentConfirmed(EnrollmentConfirmed event) {
        log.info("Welcome {}! You are now enrolled in '{}' ({}).",
                event.studentName(), event.courseTitle(), event.cohortName());
    }
}