package com.route.lms.cohort.dto;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;

import java.time.LocalDate;

public record CohortResponse(
        Long id,
        Long courseId,
        String courseTitle,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        Integer capacity,
        CohortStatus status
) {

    public static CohortResponse from(Cohort cohort) {
        return new CohortResponse(
                cohort.getId(),
                cohort.getCourse().getId(),
                cohort.getCourse().getTitle(),
                cohort.getName(),
                cohort.getStartDate(),
                cohort.getEndDate(),
                cohort.getCapacity(),
                cohort.getStatus()
        );
    }
}