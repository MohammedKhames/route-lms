package com.route.lms.assignment.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.Submission;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class GradeCalculator {

    public BigDecimal calculate(List<Assignment> assignments, List<Submission> studentSubmissions) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}