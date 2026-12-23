package com.route.lms.assignment.dto;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;

import java.time.LocalDateTime;

public record AssignmentResponse(
        Long id,
        Long cohortId,
        String title,
        String description,
        Integer maxScore,
        LocalDateTime dueAt,
        LatePolicy latePolicy,
        Integer penaltyPercent
) {

    public static AssignmentResponse from(Assignment assignment) {
        return new AssignmentResponse(
                assignment.getId(),
                assignment.getCohort().getId(),
                assignment.getTitle(),
                assignment.getDescription(),
                assignment.getMaxScore(),
                assignment.getDueAt(),
                assignment.getLatePolicy(),
                assignment.getPenaltyPercent()
        );
    }
}