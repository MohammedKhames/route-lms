package com.route.lms.assignment.repository;

import com.route.lms.assignment.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByCohortId(Long cohortId);
}