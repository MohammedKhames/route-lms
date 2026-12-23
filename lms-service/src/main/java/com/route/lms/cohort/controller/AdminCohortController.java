package com.route.lms.cohort.controller;

import com.route.lms.cohort.dto.CloseCohortResponse;
import com.route.lms.cohort.dto.CohortRequest;
import com.route.lms.cohort.dto.CohortResponse;
import com.route.lms.cohort.dto.CohortStatusRequest;
import com.route.lms.cohort.service.CohortClosingService;
import com.route.lms.cohort.service.CohortService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/cohorts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCohortController {

    private final CohortService cohortService;
    private final CohortClosingService cohortClosingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CohortResponse open(@Valid @RequestBody CohortRequest request) {
        return cohortService.open(request);
    }

    @PatchMapping("/{id}/status")
    public CohortResponse changeStatus(@PathVariable Long id,
                                       @Valid @RequestBody CohortStatusRequest request) {
        return cohortService.changeStatus(id, request.status());
    }

    @PostMapping("/{id}/close")
    public CloseCohortResponse close(@PathVariable Long id) {
        return cohortClosingService.close(id);
    }
}