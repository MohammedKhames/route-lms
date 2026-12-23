package com.route.lms.cohort.entity;

public enum CohortStatus {
    OPEN,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    public boolean canChangeTo(CohortStatus target) {
        return switch (this) {
            case OPEN -> target == IN_PROGRESS || target == CANCELLED;
            case IN_PROGRESS -> target == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}