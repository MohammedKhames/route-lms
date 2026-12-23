package com.route.lms.course.controller;

import com.route.lms.common.security.AuthUser;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.CourseResponse;
import com.route.lms.course.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public CourseResponse create(@Valid @RequestBody CourseRequest request,
                                 @AuthenticationPrincipal AuthUser currentUser) {
        return courseService.create(request, currentUser);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public CourseResponse update(@PathVariable Long id,
                                 @Valid @RequestBody CourseRequest request,
                                 @AuthenticationPrincipal AuthUser currentUser) {
        return courseService.update(id, request, currentUser);
    }
}