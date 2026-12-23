package com.route.lms.report.controller;

import com.route.lms.report.dto.CohortReportResponse;
import com.route.lms.report.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/cohorts")
    public List<CohortReportResponse> cohortReport(
            @RequestParam(defaultValue = "0") long minEnrollments) {
        return reportService.cohortReport(minEnrollments);
    }
}