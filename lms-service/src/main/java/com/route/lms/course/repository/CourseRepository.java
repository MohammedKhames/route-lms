package com.route.lms.course.repository;

import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface CourseRepository extends JpaRepository<Course, Long> {

    boolean existsByTitle(String title);

    boolean existsByTitleAndIdNot(String title, Long id);
    @Query("""
            SELECT c FROM Course c
            JOIN FETCH c.instructor
            LEFT JOIN FETCH c.tags
            LEFT JOIN FETCH c.lessons
            WHERE c.id = :id
            """)
    Optional<Course> findDetailsById(@Param("id") Long id);
    @EntityGraph(attributePaths = "instructor")
    @Query("""
            SELECT c FROM Course c
            WHERE c.status = :status
              AND (:titlePattern IS NULL OR LOWER(c.title) LIKE :titlePattern)
              AND (:level IS NULL OR c.level = :level)
              AND (:tag IS NULL OR EXISTS (
                    SELECT 1 FROM Course c2 JOIN c2.tags t
                    WHERE c2.id = c.id AND t.name = :tag))
            """)
    Page<Course> search(@Param("status") CourseStatus status,
                        @Param("titlePattern") String titlePattern,
                        @Param("level") CourseLevel level,
                        @Param("tag") String tag,
                        Pageable pageable);
}