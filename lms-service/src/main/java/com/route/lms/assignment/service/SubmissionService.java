package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.GradeRequest;
import com.route.lms.assignment.dto.SubmissionRequest;
import com.route.lms.assignment.dto.SubmissionResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.entity.SubmissionStatus;
import com.route.lms.assignment.event.SubmissionGraded;
import com.route.lms.assignment.policy.LatePolicyFactory;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.common.exception.BadRequestException;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.user.entity.Role;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final LatePolicyFactory latePolicyFactory;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;   // 🆕

    @Transactional
    public SubmissionResponse submit(Long assignmentId, SubmissionRequest request, AuthUser currentUser) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new NotFoundException("Assignment not found"));
        Long studentId = currentUser.id();

        boolean activelyEnrolled = enrollmentRepository.existsByStudentIdAndCohortIdAndStatus(
                studentId, assignment.getCohort().getId(), EnrollmentStatus.ACTIVE);
        if (!activelyEnrolled) {
            throw new AccessDeniedException("You need an active enrollment in this cohort to submit");
        }

        if (submissionRepository.existsByAssignmentIdAndStudentId(assignmentId, studentId)) {
            throw new ConflictException("ALREADY_SUBMITTED", "You have already submitted this assignment");
        }

        boolean late = LocalDateTime.now(clock).isAfter(assignment.getDueAt());
        latePolicyFactory.get(assignment.getLatePolicy()).checkSubmission(late);

        Submission submission = Submission.builder()
                .assignment(assignment)
                .student(userRepository.getReferenceById(studentId))
                .content(request.content())
                .late(late)
                .build();

        Submission saved = submissionRepository.save(submission);
        log.info("Student {} submitted assignment {} (late={})", studentId, assignmentId, late);
        return SubmissionResponse.from(saved);
    }

    @Transactional
    public SubmissionResponse grade(Long submissionId, GradeRequest request, AuthUser currentUser) {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new NotFoundException("Submission not found"));
        Assignment assignment = submission.getAssignment();

        if (!isCourseInstructor(assignment, currentUser)) {
            throw new AccessDeniedException("Only the course instructor can grade submissions");
        }

        BigDecimal maxScore = BigDecimal.valueOf(assignment.getMaxScore());
        if (request.score().compareTo(maxScore) > 0) {
            throw new BadRequestException("INVALID_SCORE", "score must be between 0 and " + assignment.getMaxScore());
        }

        BigDecimal finalScore = latePolicyFactory.get(assignment.getLatePolicy())
                .finalScore(request.score(), submission.getLate(), assignment);

        submission.setScore(request.score());
        submission.setFinalScore(finalScore);
        submission.setFeedback(request.feedback());
        submission.setStatus(SubmissionStatus.GRADED);

        // 🆕 delivered to listeners only after this transaction commits
        eventPublisher.publishEvent(new SubmissionGraded(
                submission.getId(),
                submission.getStudent().getId(),
                assignment.getTitle(),
                finalScore));

        log.info("Submission {} graded: score={}, finalScore={}", submissionId, request.score(), finalScore);
        return SubmissionResponse.from(submission);
    }

    @Transactional(readOnly = true)
    public SubmissionResponse getById(Long submissionId, AuthUser currentUser) {
        Submission submission = submissionRepository.findById(submissionId)
                .filter(s -> canView(s, currentUser))
                .orElseThrow(() -> new NotFoundException("Submission not found"));
        return SubmissionResponse.from(submission);
    }

    private boolean canView(Submission submission, AuthUser currentUser) {
        boolean isAdmin = currentUser.role() == Role.ADMIN;
        boolean isAuthor = submission.getStudent().getId().equals(currentUser.id());
        return isAdmin || isAuthor || isCourseInstructor(submission.getAssignment(), currentUser);
    }

    private boolean isCourseInstructor(Assignment assignment, AuthUser currentUser) {
        return assignment.getCohort().getCourse().getInstructor().getId().equals(currentUser.id());
    }
}