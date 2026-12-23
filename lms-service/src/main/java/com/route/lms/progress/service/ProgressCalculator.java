package com.route.lms.progress.service;

public final class ProgressCalculator {

    private ProgressCalculator() {
    }

    public static int percentage(long completed, long total) {
        if (total <= 0) {
            return 0;
        }
        return (int) Math.round(completed * 100.0 / total);
    }
}