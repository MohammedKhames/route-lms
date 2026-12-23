package com.route.lms.assignment.dto;

import com.route.lms.assignment.entity.LatePolicy;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record AssignmentRequest(

        @NotBlank
        @Size(max = 200)
        String title,

        @NotBlank
        String description,

        @NotNull
        @Positive
        Integer maxScore,

        @NotNull
        LocalDateTime dueAt,

        @NotNull
        LatePolicy latePolicy,

        @Min(0)
        @Max(50)
        Integer penaltyPercent
) {
}