package com.route.lms.cohort.service;

import com.route.lms.cohort.dto.CohortRequest;
import com.route.lms.cohort.dto.CohortResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BadRequestException;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CohortService {

    private final CohortRepository cohortRepository;
    private final CourseRepository courseRepository;

    @Transactional
    public CohortResponse open(CohortRequest request) {
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new NotFoundException("Course not found"));

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ConflictException("COURSE_NOT_PUBLISHED", "Cohorts can only be opened for a PUBLISHED course");
        }
        if (!request.endDate().isAfter(request.startDate())) {
            throw new BadRequestException("INVALID_DATES", "endDate must be after startDate");
        }

        Cohort cohort = Cohort.builder()
                .course(course)
                .name(request.name().trim())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .capacity(request.capacity())
                .build();

        Cohort saved = cohortRepository.save(cohort);
        log.info("Cohort {} opened for course {}", saved.getId(), course.getId());
        return CohortResponse.from(saved);
    }

    @Transactional
    public CohortResponse changeStatus(Long id, CohortStatus target) {
        Cohort cohort = findCohort(id);

        if (!cohort.getStatus().canChangeTo(target)) {
            throw new ConflictException("INVALID_STATUS_TRANSITION",
                    "Cannot change cohort status from " + cohort.getStatus() + " to " + target);
        }

        cohort.setStatus(target);
        log.info("Cohort {} status changed to {}", id, target);
        return CohortResponse.from(cohort);
    }

    public Cohort findCohort(Long id) {
        return cohortRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cohort not found"));
    }
}