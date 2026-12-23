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
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.dto.LessonResponse;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.course.dto.CourseSummaryResponse;
import com.route.lms.course.entity.CourseLevel;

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


    @PostMapping("/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public LessonResponse addLesson(@PathVariable Long id,
                                    @Valid @RequestBody LessonRequest request,
                                    @AuthenticationPrincipal AuthUser currentUser) {
        return courseService.addLesson(id, request, currentUser);
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public CourseResponse publish(@PathVariable Long id,
                                  @AuthenticationPrincipal AuthUser currentUser) {
        return courseService.publish(id, currentUser);
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public CourseResponse archive(@PathVariable Long id,
                                  @AuthenticationPrincipal AuthUser currentUser) {
        return courseService.archive(id, currentUser);
    }

    @GetMapping
    public PageResponse<CourseSummaryResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CourseLevel level,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "newest") String sort) {
        return courseService.list(q, level, tag, page, size, sort);
    }

    @GetMapping("/{id}")
    public CourseResponse getById(@PathVariable Long id) {
        return courseService.getById(id);
    }
}