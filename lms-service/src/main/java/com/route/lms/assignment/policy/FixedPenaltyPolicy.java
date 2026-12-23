package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component("fixedPenaltyPolicy")
public class FixedPenaltyPolicy implements LatePolicyStrategy {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public void checkSubmission(boolean late) {
        // late submissions are accepted; they are only marked late
    }

    @Override
    public BigDecimal finalScore(BigDecimal score, boolean late, Assignment assignment) {
        if (!late) {
            return score;
        }
        BigDecimal keepPercent = HUNDRED.subtract(BigDecimal.valueOf(assignment.getPenaltyPercent()));
        return score.multiply(keepPercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }
}