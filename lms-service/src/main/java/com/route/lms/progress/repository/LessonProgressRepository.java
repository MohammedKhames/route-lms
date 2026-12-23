package com.route.lms.progress.repository;

import com.route.lms.common.dto.IdCount;
import com.route.lms.progress.entity.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    @Query("""
            SELECT new com.route.lms.common.dto.IdCount(lp.enrollment.id, COUNT(lp))
            FROM LessonProgress lp
            WHERE lp.enrollment.student.id = :studentId
            GROUP BY lp.enrollment.id
            """)
    List<IdCount> countCompletedPerEnrollment(@Param("studentId") Long studentId);

    Optional<LessonProgress> findByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);

    long countByEnrollmentId(Long enrollmentId);
}