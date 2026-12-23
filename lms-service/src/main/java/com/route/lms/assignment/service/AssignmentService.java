package com.route.lms.assignment.service;

import com.route.lms.assignment.dto.AssignmentRequest;
import com.route.lms.assignment.dto.AssignmentResponse;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BadRequestException;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.common.security.AuthUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final CohortRepository cohortRepository;

    @Transactional
    public AssignmentResponse create(Long cohortId, AssignmentRequest request, AuthUser currentUser) {
        Cohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> new NotFoundException("Cohort not found"));

        if (!cohort.getCourse().getInstructor().getId().equals(currentUser.id())) {
            throw new AccessDeniedException("Only the course instructor can create assignments");
        }

        if (cohort.getStatus() == CohortStatus.COMPLETED || cohort.getStatus() == CohortStatus.CANCELLED) {
            throw new ConflictException("COHORT_CLOSED", "Assignments cannot be added to a completed or cancelled cohort");
        }

        Integer penalty = null;
        if (request.latePolicy() == LatePolicy.FIXED_PENALTY) {
            if (request.penaltyPercent() == null) {
                throw new BadRequestException("PENALTY_REQUIRED",
                        "penaltyPercent is required when latePolicy is FIXED_PENALTY");
            }
            penalty = request.penaltyPercent();
        }

        Assignment assignment = Assignment.builder()
                .cohort(cohort)
                .title(request.title().trim())
                .description(request.description())
                .maxScore(request.maxScore())
                .dueAt(request.dueAt())
                .latePolicy(request.latePolicy())
                .penaltyPercent(penalty)
                .build();

        Assignment saved = assignmentRepository.save(assignment);
        log.info("Assignment {} created in cohort {}", saved.getId(), cohortId);
        return AssignmentResponse.from(saved);
    }
}