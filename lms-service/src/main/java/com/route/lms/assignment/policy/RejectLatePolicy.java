package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.common.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component("rejectLatePolicy")
public class RejectLatePolicy implements LatePolicyStrategy {

    @Override
    public void checkSubmission(boolean late) {
        if (late) {
            throw new BusinessRuleException("DEADLINE_PASSED", "The deadline for this assignment has passed");
        }
    }

    @Override
    public BigDecimal finalScore(BigDecimal score, boolean late, Assignment assignment) {
        return score;
    }
}