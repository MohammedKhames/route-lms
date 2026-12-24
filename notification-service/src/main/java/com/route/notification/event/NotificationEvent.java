package com.route.notification.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = EnrollmentConfirmed.class, name = "ENROLLMENT_CONFIRMED"),
        @JsonSubTypes.Type(value = SubmissionGraded.class, name = "SUBMISSION_GRADED"),
        @JsonSubTypes.Type(value = CertificateIssued.class, name = "CERTIFICATE_ISSUED")
})
public sealed interface NotificationEvent
        permits EnrollmentConfirmed, SubmissionGraded, CertificateIssued {
}