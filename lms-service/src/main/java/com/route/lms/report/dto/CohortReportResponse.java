package com.route.lms.report.dto;

import com.route.lms.report.entity.CohortReport;

import java.math.BigDecimal;

public record CohortReportResponse(
        Long cohortId,
        String courseTitle,
        String cohortName,
        Long enrolledCount,
        Long passedCount,
        BigDecimal averageGrade
) {

    public static CohortReportResponse from(CohortReport report) {
        return new CohortReportResponse(
                report.getCohortId(),
                report.getCourseTitle(),
                report.getCohortName(),
                report.getEnrolledCount(),
                report.getPassedCount(),
                report.getAverageGrade()
        );
    }
}