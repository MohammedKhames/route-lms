package com.route.lms.progress.service;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.common.security.AuthUser;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.progress.dto.LessonProgressResponse;
import com.route.lms.progress.entity.LessonProgress;
import com.route.lms.progress.repository.LessonProgressRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LessonProgressService {

    private final EnrollmentRepository enrollmentRepository;
    private final LessonRepository lessonRepository;
    private final LessonProgressRepository lessonProgressRepository;

    @Transactional
    public LessonProgressResponse completeLesson(Long enrollmentId, Long lessonId, AuthUser currentUser) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .filter(e -> e.getStudent().getId().equals(currentUser.id()))
                .orElseThrow(() -> new NotFoundException("Enrollment not found"));

        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            throw new ConflictException("ENROLLMENT_NOT_ACTIVE", "Only an active enrollment can complete lessons");
        }

        Cohort cohort = enrollment.getCohort();
        if (cohort.getStatus() != CohortStatus.IN_PROGRESS) {
            throw new ConflictException("COHORT_NOT_IN_PROGRESS", "Lessons can only be completed while the cohort is in progress");
        }

        Long courseId = cohort.getCourse().getId();
        Lesson lesson = lessonRepository.findById(lessonId)
                .filter(l -> l.getCourse().getId().equals(courseId))
                .orElseThrow(() -> new NotFoundException("Lesson not found in this course"));

        LessonProgress progress = lessonProgressRepository
                .findByEnrollmentIdAndLessonId(enrollmentId, lessonId)
                .orElseGet(() -> {
                    LessonProgress created = lessonProgressRepository.save(LessonProgress.builder()
                            .enrollment(enrollment)
                            .lesson(lesson)
                            .build());
                    log.info("Enrollment {} completed lesson {}", enrollmentId, lessonId);
                    return created;
                });

        long completed = lessonProgressRepository.countByEnrollmentId(enrollmentId);
        long total = lessonRepository.countByCourseId(courseId);

        return new LessonProgressResponse(
                progress.getId(),
                enrollmentId,
                lessonId,
                lesson.getTitle(),
                progress.getCompletedAt(),
                ProgressCalculator.percentage(completed, total)
        );
    }
}