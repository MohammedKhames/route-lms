package com.route.lms.enrollment.service;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.common.security.AuthUser;
import com.route.lms.enrollment.dto.LeaderboardEntryResponse;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class LeaderboardService {

    private static final int TOP = 10;

    private static final Comparator<Enrollment> BY_GRADE_DESC_THEN_NAME_ASC =
            Comparator.comparing(Enrollment::getFinalGrade, Comparator.reverseOrder())
                    .thenComparing(e -> e.getStudent().getFullName());

    private final CohortRepository cohortRepository;
    private final EnrollmentRepository enrollmentRepository;

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> leaderboard(Long cohortId, AuthUser currentUser) {
        Cohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> new NotFoundException("Cohort not found"));

        boolean isInstructor = cohort.getCourse().getInstructor().getId().equals(currentUser.id());
        boolean isStudent = enrollmentRepository.existsByStudentIdAndCohortId(currentUser.id(), cohortId);
        if (!isInstructor && !isStudent) {
            throw new AccessDeniedException("Only students of this cohort and its instructor can view the leaderboard");
        }

        List<Enrollment> top = enrollmentRepository.findAllByCohortIdAndFinalGradeIsNotNull(cohortId)
                .stream()
                .sorted(BY_GRADE_DESC_THEN_NAME_ASC)
                .limit(TOP)
                .toList();

        return IntStream.range(0, top.size())
                .mapToObj(i -> {
                    Enrollment e = top.get(i);
                    return new LeaderboardEntryResponse(
                            i + 1,
                            e.getStudent().getId(),
                            e.getStudent().getFullName(),
                            e.getFinalGrade(),
                            e.getStatus());
                })
                .toList();
    }
}