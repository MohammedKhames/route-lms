package com.route.lms.assignment.controller;

import com.route.lms.assignment.dto.SubmissionRequest;
import com.route.lms.assignment.dto.SubmissionResponse;
import com.route.lms.assignment.service.SubmissionService;
import com.route.lms.common.security.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.route.lms.assignment.dto.GradeRequest;
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    @PostMapping("/assignments/{id}/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public SubmissionResponse submit(@PathVariable Long id,
                                     @Valid @RequestBody SubmissionRequest request,
                                     @AuthenticationPrincipal AuthUser currentUser) {
        return submissionService.submit(id, request, currentUser);
    }

    @PutMapping("/submissions/{id}/grade")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public SubmissionResponse grade(@PathVariable Long id,
                                    @Valid @RequestBody GradeRequest request,
                                    @AuthenticationPrincipal AuthUser currentUser) {
        return submissionService.grade(id, request, currentUser);
    }

    @GetMapping("/submissions/{id}")
    public SubmissionResponse getById(@PathVariable Long id,
                                      @AuthenticationPrincipal AuthUser currentUser) {
        return submissionService.getById(id, currentUser);
    }
}