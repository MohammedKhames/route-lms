package com.route.lms.progress.controller;

import com.route.lms.common.security.AuthUser;
import com.route.lms.progress.dto.LessonProgressResponse;
import com.route.lms.progress.service.LessonProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/enrollments")
@RequiredArgsConstructor
public class LessonProgressController {

    private final LessonProgressService lessonProgressService;

    @PostMapping("/{id}/lessons/{lessonId}/complete")
    @PreAuthorize("hasRole('STUDENT')")
    public LessonProgressResponse completeLesson(@PathVariable Long id,
                                                 @PathVariable Long lessonId,
                                                 @AuthenticationPrincipal AuthUser currentUser) {
        return lessonProgressService.completeLesson(id, lessonId, currentUser);
    }
}