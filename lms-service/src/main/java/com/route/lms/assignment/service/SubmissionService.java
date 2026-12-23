package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.SubmissionRequest;
import com.route.lms.assignment.dto.SubmissionResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.policy.LatePolicyFactory;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assignment.repository.SubmissionRepository;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}