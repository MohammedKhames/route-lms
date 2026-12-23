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
import com.route.lms.common.dto.IdCount;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.dto.MyEnrollmentResponse;
import com.route.lms.enrollment.dto.RosterEntryResponse;
import com.route.lms.progress.repository.LessonProgressRepository;
import com.route.lms.progress.service.ProgressCalculator;
import com.route.lms.user.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentService {
    private static final int MAX_PAGE_SIZE = 50;

    private final EnrollmentRepository enrollmentRepository;
    private final CohortRepository cohortRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final LessonProgressRepository lessonProgressRepository;
    private final LessonRepository lessonRepository;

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

    @Transactional
    public EnrollmentResponse withdraw(Long enrollmentId, AuthUser currentUser) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .filter(e -> e.getStudent().getId().equals(currentUser.id()))
                .orElseThrow(() -> new NotFoundException("Enrollment not found"));

        if (enrollment.getCohort().getStatus() == CohortStatus.COMPLETED) {
            throw new ConflictException("COHORT_COMPLETED", "You cannot withdraw from a completed cohort");
        }
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new ConflictException("ENROLLMENT_NOT_ACTIVE", "Only an active enrollment can be withdrawn");
        }

        enrollment.setStatus(EnrollmentStatus.WITHDRAWN);
        log.info("Enrollment {} withdrawn by student {}", enrollmentId, currentUser.id());
        return EnrollmentResponse.from(enrollment);
    }

    @Transactional(readOnly = true)
    public List<MyEnrollmentResponse> myEnrollments(AuthUser currentUser) {
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdOrderByEnrolledAtDesc(currentUser.id());
        if (enrollments.isEmpty()) {
            return List.of();
        }

        Map<Long, Long> completedByEnrollment = lessonProgressRepository
                .countCompletedPerEnrollment(currentUser.id()).stream()
                .collect(Collectors.toMap(IdCount::id, IdCount::count));

        Set<Long> courseIds = enrollments.stream()
                .map(e -> e.getCohort().getCourse().getId())
                .collect(Collectors.toSet());
        Map<Long, Long> lessonsByCourse = lessonRepository.countPerCourse(courseIds).stream()
                .collect(Collectors.toMap(IdCount::id, IdCount::count));

        return enrollments.stream()
                .map(e -> {
                    long completed = completedByEnrollment.getOrDefault(e.getId(), 0L);
                    long total = lessonsByCourse.getOrDefault(e.getCohort().getCourse().getId(), 0L);
                    return new MyEnrollmentResponse(
                            e.getId(),
                            e.getCohort().getId(),
                            e.getCohort().getCourse().getTitle(),
                            e.getCohort().getName(),
                            e.getStatus(),
                            ProgressCalculator.percentage(completed, total),
                            e.getFinalGrade()
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<RosterEntryResponse> roster(Long cohortId, int page, int size, AuthUser currentUser) {
        Cohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> new NotFoundException("Cohort not found"));

        boolean isAdmin = currentUser.role() == Role.ADMIN;
        boolean isCourseInstructor = cohort.getCourse().getInstructor().getId().equals(currentUser.id());
        if (!isAdmin && !isCourseInstructor) {
            throw new AccessDeniedException("Only an admin or the course instructor can view the roster");
        }

        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<RosterEntryResponse> result = enrollmentRepository
                .findByCohortId(cohortId, PageRequest.of(Math.max(page, 0), safeSize, Sort.by("enrolledAt")))
                .map(RosterEntryResponse::from);

        return PageResponse.from(result);
    }
}