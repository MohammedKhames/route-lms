package com.route.lms.course.repository;

import com.route.lms.common.dto.IdCount;
import com.route.lms.course.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    boolean existsByCourseIdAndOrderIndex(Long courseId, Integer orderIndex);

    boolean existsByCourseId(Long courseId);
    long countByCourseId(Long courseId);
    @Query("""
            SELECT new com.route.lms.common.dto.IdCount(l.course.id, COUNT(l))
            FROM Lesson l
            WHERE l.course.id IN :courseIds
            GROUP BY l.course.id
            """)
    List<IdCount> countPerCourse(@Param("courseIds") Collection<Long> courseIds);
}