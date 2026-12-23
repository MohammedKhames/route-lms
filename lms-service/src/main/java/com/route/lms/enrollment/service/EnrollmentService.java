package com.route.lms.enrollment.service;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BusinessRuleException;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.common.security.AuthUser;
import com.route.lms.course.entity.Course;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.route.lms.enrollment.event.EnrollmentConfirmed;
import org.springframework.context.ApplicationEventPublisher;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CohortRepository cohortRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public EnrollmentResponse enroll(Long cohortId, AuthUser currentUser) {
        Cohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> new NotFoundException("Cohort not found"));
        Long studentId = currentUser.id();

        // Rule 1: the cohort is OPEN
        if (cohort.getStatus() != CohortStatus.OPEN) {
            throw new ConflictException("COHORT_NOT_OPEN", "This cohort is not open for enrollment");
        }

        // Rule 2: the student is not already enrolled in this cohort
        if (enrollmentRepository.existsByStudentIdAndCohortId(studentId, cohortId)) {
            throw new ConflictException("ALREADY_ENROLLED", "You are already enrolled in this cohort");
        }

        // Rule 3: the student passed the prerequisite course (if any)
        Course prerequisite = cohort.getCourse().getPrerequisite();
        if (prerequisite != null && !enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatus(
                studentId, prerequisite.getId(), EnrollmentStatus.PASSED)) {
            throw new BusinessRuleException("PREREQUISITE_NOT_MET",
                    "You must pass the prerequisite course before enrolling");
        }

        // Rule 4: there is a free seat
        long activeCount = enrollmentRepository.countByCohortIdAndStatus(cohortId, EnrollmentStatus.ACTIVE);
        if (activeCount >= cohort.getCapacity()) {
            throw new ConflictException("COHORT_FULL", "This cohort has no free seats");
        }

        Enrollment enrollment = Enrollment.builder()
                .student(userRepository.getReferenceById(studentId))
                .cohort(cohort)
                .build();

        Enrollment saved = enrollmentRepository.save(enrollment);
        log.info("Student {} enrolled in cohort {}", studentId, cohortId);
        eventPublisher.publishEvent(new EnrollmentConfirmed(
                saved.getId(),
                studentId,
                currentUser.fullName(),
                cohort.getCourse().getTitle(),
                cohort.getName()
        ));
        return EnrollmentResponse.from(saved);
    }
}