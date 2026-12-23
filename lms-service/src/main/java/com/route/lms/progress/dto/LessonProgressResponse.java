package com.route.lms.progress.dto;

import java.time.LocalDateTime;

public record LessonProgressResponse(
        Long id,
        Long enrollmentId,
        Long lessonId,
        String lessonTitle,
        LocalDateTime completedAt,
        int progressPercentage
) {
}