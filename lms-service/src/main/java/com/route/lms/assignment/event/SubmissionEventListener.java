package com.route.lms.assignment.event;

import com.route.lms.common.notification.NotificationClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class SubmissionEventListener {

    private final NotificationClient notificationClient;

    @TransactionalEventListener
    public void onSubmissionGraded(SubmissionGraded event) {
        log.info("Submission {} of student {} graded: final score {}",
                event.submissionId(), event.studentId(), event.finalScore());
        notificationClient.submissionGraded(event.studentId(), event.assignmentTitle(), event.finalScore());
    }
}