package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;

import java.time.LocalDateTime;

public record CourseSummaryResponse(
        Long id,
        String title,
        CourseLevel level,
        String instructorName,
        LocalDateTime createdAt
) {

    public static CourseSummaryResponse from(Course course) {
        return new CourseSummaryResponse(
                course.getId(),
                course.getTitle(),
                course.getLevel(),
                course.getInstructor().getFullName(),
                course.getCreatedAt()
        );
    }
}