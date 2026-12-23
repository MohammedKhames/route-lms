package com.route.lms.course.dto;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Tag;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

public record CourseResponse(
        Long id,
        String title,
        String description,
        CourseLevel level,
        CourseStatus status,
        Long instructorId,
        String instructorName,
        Long prerequisiteId,
        List<String> tags,
        List<LessonResponse> lessons,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) implements Serializable {

    public static CourseResponse from(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getTitle(),
                course.getDescription(),
                course.getLevel(),
                course.getStatus(),
                course.getInstructor().getId(),
                course.getInstructor().getFullName(),
                course.getPrerequisite() != null ? course.getPrerequisite().getId() : null,
                course.getTags().stream().map(Tag::getName).sorted().toList(),
                course.getLessons().stream().map(LessonResponse::from).toList(),
                course.getCreatedAt(),
                course.getUpdatedAt()
        );
    }
}