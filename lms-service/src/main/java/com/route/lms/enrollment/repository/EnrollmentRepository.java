package com.route.lms.enrollment.repository;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCohortId(Long studentId, Long cohortId);

    boolean existsByStudentIdAndCohortCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);

    long countByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);
}