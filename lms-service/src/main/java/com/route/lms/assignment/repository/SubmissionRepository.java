package com.route.lms.assignment.repository;

import com.route.lms.assignment.entity.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);
    @EntityGraph(attributePaths = {"assignment", "student"})
    List<Submission> findByAssignmentCohortId(Long cohortId);
}