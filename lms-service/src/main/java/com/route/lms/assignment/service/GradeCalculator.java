package com.route.lms.assignment.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class GradeCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int SCALE = 2;

    /**
     * Final grade = sum of the student's finalScores / sum of maxScores of all the assignments x 100.
     * A missing (or not yet graded) submission counts as 0.
     */
    public BigDecimal calculate(List<Assignment> assignments, List<Submission> studentSubmissions) {
        BigDecimal totalMaxScore = assignments.stream()
                .map(assignment -> BigDecimal.valueOf(assignment.getMaxScore()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalMaxScore.signum() == 0) {
            return BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
        }

        Set<Long> assignmentIds = assignments.stream()
                .map(Assignment::getId)
                .collect(Collectors.toSet());

        BigDecimal totalEarned = studentSubmissions.stream()
                .filter(submission -> assignmentIds.contains(submission.getAssignment().getId()))
                .map(Submission::getFinalScore)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return totalEarned
                .multiply(HUNDRED)
                .divide(totalMaxScore, SCALE, RoundingMode.HALF_UP);
    }
}