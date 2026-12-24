package com.route.notification.service;

import com.route.notification.dto.InternalNotificationRequest;
import com.route.notification.dto.NotificationResponse;
import com.route.notification.entity.Notification;
import com.route.notification.entity.NotificationType;
import com.route.notification.event.CertificateIssued;
import com.route.notification.event.EnrollmentConfirmed;
import com.route.notification.event.NotificationEvent;
import com.route.notification.event.SubmissionGraded;
import com.route.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int MAX_MESSAGE_LENGTH = 500;

    private final NotificationRepository notificationRepository;

    private record Content(NotificationType type, String title, String message) {
    }

    @Transactional
    public NotificationResponse create(InternalNotificationRequest request) {
        Content content = buildContent(request.event());

        Notification saved = notificationRepository.save(Notification.builder()
                .userId(request.userId())
                .type(content.type())
                .title(content.title())
                .message(truncate(content.message()))
                .build());

        log.info("Notification {} ({}) stored for user {}", saved.getId(), saved.getType(), saved.getUserId());
        return NotificationResponse.from(saved);
    }

    private Content buildContent(NotificationEvent event) {
        return switch (event) {
            case EnrollmentConfirmed e -> new Content(
                    NotificationType.ENROLLMENT_CONFIRMED,
                    "Enrollment confirmed",
                    "You are now enrolled in '%s' (%s).".formatted(e.courseTitle(), e.cohortName()));
            case SubmissionGraded g -> new Content(
                    NotificationType.SUBMISSION_GRADED,
                    "Submission graded",
                    "Your submission for '%s' was graded. Final score: %s.".formatted(
                            g.assignmentTitle(), g.finalScore().toPlainString()));
            case CertificateIssued c -> new Content(
                    NotificationType.CERTIFICATE_ISSUED,
                    "Certificate issued",
                    "Congratulations! Your certificate for '%s' is ready. Verification code: %s.".formatted(
                            c.courseTitle(), c.verificationCode()));
        };
    }

    private String truncate(String message) {
        return message.length() <= MAX_MESSAGE_LENGTH ? message : message.substring(0, MAX_MESSAGE_LENGTH);
    }
}