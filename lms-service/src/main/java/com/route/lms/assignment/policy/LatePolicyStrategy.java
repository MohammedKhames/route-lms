package com.route.lms.assignment.policy;

import com.route.lms.assignment.entity.Assignment;

import java.math.BigDecimal;

public interface LatePolicyStrategy {

    /** Called on every submission. Throws if the submission is not allowed. */
    void checkSubmission(boolean late);

    /** The score after applying this policy's penalty (if any). */
    BigDecimal finalScore(BigDecimal score, boolean late, Assignment assignment);
}