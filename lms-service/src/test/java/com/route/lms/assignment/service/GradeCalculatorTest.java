package com.route.lms.assignment.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.assignment.entity.Submission;
import com.route.lms.assignment.policy.FixedPenaltyPolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GradeCalculatorTest {

    private final GradeCalculator calculator = new GradeCalculator();

    // ===== helpers =====

    private Assignment assignment(long id, int maxScore) {
        return Assignment.builder()
                .id(id)
                .maxScore(maxScore)
                .latePolicy(LatePolicy.REJECT_LATE)
                .build();
    }

    private Submission submission(Assignment assignment, String finalScore) {
        return Submission.builder()
                .assignment(assignment)
                .finalScore(finalScore == null ? null : new BigDecimal(finalScore))
                .build();
    }

    // ===== tests =====

    @Test
    @DisplayName("no submissions at all gives 0.00")
    void noSubmissions() {
        List<Assignment> assignments = List.of(assignment(1, 100), assignment(2, 50));

        BigDecimal grade = calculator.calculate(assignments, List.of());

        assertThat(grade).isEqualByComparingTo("0.00");
        assertThat(grade.scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("full marks on every assignment gives 100.00")
    void fullMarks() {
        Assignment a1 = assignment(1, 100);
        Assignment a2 = assignment(2, 50);

        BigDecimal grade = calculator.calculate(
                List.of(a1, a2),
                List.of(submission(a1, "100"), submission(a2, "50")));

        assertThat(grade).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("a missing submission counts as 0")
    void missingSubmissionCountsAsZero() {
        Assignment a1 = assignment(1, 100);
        Assignment a2 = assignment(2, 100);

        // 80 out of (100 + 100) = 40%
        BigDecimal grade = calculator.calculate(List.of(a1, a2), List.of(submission(a1, "80")));

        assertThat(grade).isEqualByComparingTo("40.00");
    }

    @Test
    @DisplayName("a late submission with a fixed penalty uses the reduced finalScore")
    void lateSubmissionWithPenalty() {
        Assignment a1 = Assignment.builder()
                .id(1L)
                .maxScore(100)
                .latePolicy(LatePolicy.FIXED_PENALTY)
                .penaltyPercent(20)
                .build();

        // score 80, late, 20% penalty -> finalScore 64.00
        BigDecimal finalScore = new FixedPenaltyPolicy().finalScore(new BigDecimal("80"), true, a1);
        Submission late = Submission.builder().assignment(a1).late(true).finalScore(finalScore).build();

        BigDecimal grade = calculator.calculate(List.of(a1), List.of(late));

        assertThat(finalScore).isEqualByComparingTo("64.00");
        assertThat(grade).isEqualByComparingTo("64.00");
    }

    @Test
    @DisplayName("rounds to 2 decimal places with HALF_UP")
    void roundingHalfUp() {
        Assignment a1 = assignment(1, 3);

        // 1 / 3 * 100 = 33.333... -> 33.33
        assertThat(calculator.calculate(List.of(a1), List.of(submission(a1, "1"))))
                .isEqualByComparingTo("33.33");

        // 2 / 3 * 100 = 66.666... -> 66.67
        assertThat(calculator.calculate(List.of(a1), List.of(submission(a1, "2"))))
                .isEqualByComparingTo("66.67");
    }

    @Test
    @DisplayName("an exact half rounds up (HALF_UP)")
    void exactHalfRoundsUp() {
        Assignment a1 = assignment(1, 200);

        // 0.01 / 200 * 100 = 0.005 -> 0.01
        BigDecimal grade = calculator.calculate(List.of(a1), List.of(submission(a1, "0.01")));

        assertThat(grade).isEqualByComparingTo("0.01");
    }

    @Test
    @DisplayName("an ungraded submission (no finalScore yet) counts as 0")
    void ungradedSubmissionCountsAsZero() {
        Assignment a1 = assignment(1, 100);

        BigDecimal grade = calculator.calculate(List.of(a1), List.of(submission(a1, null)));

        assertThat(grade).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("a cohort with no assignments gives 0.00 instead of dividing by zero")
    void noAssignments() {
        BigDecimal grade = calculator.calculate(List.of(), List.of());

        assertThat(grade).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("submissions for assignments outside the list are ignored")
    void ignoresSubmissionsForOtherAssignments() {
        Assignment a1 = assignment(1, 100);
        Assignment other = assignment(99, 100);

        BigDecimal grade = calculator.calculate(List.of(a1), List.of(submission(other, "100")));

        assertThat(grade).isEqualByComparingTo("0.00");
    }
}