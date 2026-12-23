package com.route.lms.report.repository;

import com.route.lms.report.entity.CohortReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CohortReportRepository extends JpaRepository<CohortReport, Long> {

    @Query("""
            SELECT r FROM CohortReport r
            WHERE r.enrolledCount >= :minEnrollments
            ORDER BY r.averageGrade DESC NULLS LAST
            """)
    List<CohortReport> findWithMinEnrollments(@Param("minEnrollments") long minEnrollments);
}