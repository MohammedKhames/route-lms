package com.route.lms.enrollment.repository;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCohortId(Long studentId, Long cohortId);

    boolean existsByStudentIdAndCohortCourseIdAndStatus(Long studentId, Long courseId, EnrollmentStatus status);

    long countByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);
    boolean existsByStudentIdAndCohortIdAndStatus(Long studentId, Long cohortId, EnrollmentStatus status);
    @EntityGraph(attributePaths = {"cohort", "cohort.course"})
    List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(Long studentId);

    @EntityGraph(attributePaths = "student")
    Page<Enrollment> findByCohortId(Long cohortId, Pageable pageable);
    @EntityGraph(attributePaths = "student")
    List<Enrollment> findByCohortIdAndStatus(Long cohortId, EnrollmentStatus status);

    @EntityGraph(attributePaths = "student")
    List<Enrollment> findAllByCohortIdAndFinalGradeIsNotNull(Long cohortId);

}