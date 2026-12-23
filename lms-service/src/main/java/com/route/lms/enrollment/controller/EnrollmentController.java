package com.route.lms.enrollment.controller;

import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.service.EnrollmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.enrollment.dto.MyEnrollmentResponse;
import com.route.lms.enrollment.dto.RosterEntryResponse;
import com.route.lms.enrollment.dto.LeaderboardEntryResponse;
import com.route.lms.enrollment.service.LeaderboardService;

import java.util.List;
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final LeaderboardService leaderboardService;
    @PostMapping("/cohorts/{id}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public EnrollmentResponse enroll(@PathVariable Long id,
                                     @AuthenticationPrincipal AuthUser currentUser) {
        return enrollmentService.enroll(id, currentUser);
    }

    @DeleteMapping("/enrollments/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public EnrollmentResponse withdraw(@PathVariable Long id,
                                       @AuthenticationPrincipal AuthUser currentUser) {
        return enrollmentService.withdraw(id, currentUser);
    }

    @GetMapping("/enrollments/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<MyEnrollmentResponse> myEnrollments(@AuthenticationPrincipal AuthUser currentUser) {
        return enrollmentService.myEnrollments(currentUser);
    }

    @GetMapping("/admin/cohorts/{id}/enrollments")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    public PageResponse<RosterEntryResponse> roster(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @AuthenticationPrincipal AuthUser currentUser) {
        return enrollmentService.roster(id, page, size, currentUser);
    }

    @GetMapping("/cohorts/{id}/leaderboard")
    public List<LeaderboardEntryResponse> leaderboard(@PathVariable Long id,
                                                      @AuthenticationPrincipal AuthUser currentUser) {
        return leaderboardService.leaderboard(id, currentUser);
    }


}