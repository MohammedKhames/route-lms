package com.route.lms.cohort.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.assignment.service.GradeCalculator;
import com.route.lms.certificate.entity.Certificate;
import com.route.lms.certificate.event.CertificateIssued;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.certificate.service.VerificationCodeGenerator;
import com.route.lms.cohort.dto.CloseCohortResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CohortClosingService {

    private static final BigDecimal PASS_MARK = BigDecimal.valueOf(60);

    private final CohortRepository cohortRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CertificateRepository certificateRepository;
    private final GradeCalculator gradeCalculator;
    private final VerificationCodeGenerator codeGenerator;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public CloseCohortResponse close(Long cohortId) {
        Cohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> new NotFoundException("Cohort not found"));

        if (cohort.getStatus() != CohortStatus.IN_PROGRESS) {
            throw new ConflictException("COHORT_NOT_IN_PROGRESS", "Only an IN_PROGRESS cohort can be closed");
        }

        List<Assignment> assignments = assignmentRepository.findByCohortId(cohortId);
        List<Enrollment> enrollments = enrollmentRepository.findByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE);
        Map<Long, List<Submission>> submissionsByStudent = submissionRepository.findByAssignmentCohortId(cohortId)
                .stream()
                .collect(Collectors.groupingBy(s -> s.getStudent().getId()));

        String courseTitle = cohort.getCourse().getTitle();
        Set<String> usedCodes = new HashSet<>();
        int passed = 0;
        int failed = 0;

        for (Enrollment enrollment : enrollments) {
            Long studentId = enrollment.getStudent().getId();
            BigDecimal grade = gradeCalculator.calculate(
                    assignments, submissionsByStudent.getOrDefault(studentId, List.of()));
            enrollment.setFinalGrade(grade);

            if (grade.compareTo(PASS_MARK) >= 0) {
                enrollment.setStatus(EnrollmentStatus.PASSED);

                Certificate certificate = certificateRepository.save(Certificate.builder()
                        .enrollment(enrollment)
                        .verificationCode(codeGenerator.generateUnique(usedCodes))
                        .finalGrade(grade)
                        .build());

                eventPublisher.publishEvent(new CertificateIssued(
                        certificate.getId(),
                        studentId,
                        enrollment.getStudent().getFullName(),
                        courseTitle,
                        certificate.getVerificationCode(),
                        grade));
                passed++;
            } else {
                enrollment.setStatus(EnrollmentStatus.FAILED);
                failed++;
            }
        }

        cohort.setStatus(CohortStatus.COMPLETED);
        log.info("Cohort {} closed: {} passed, {} failed", cohortId, passed, failed);

        return new CloseCohortResponse(cohortId, cohort.getStatus(), passed, failed, passed);
    }
}