package com.route.lms.enrollment.service;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.BusinessRuleException;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.common.security.AuthUser;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.event.EnrollmentConfirmed;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.progress.repository.LessonProgressRepository;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    private static final Long COHORT_ID = 5L;
    private static final Long STUDENT_ID = 7L;
    private static final Long PREREQ_COURSE_ID = 1L;

    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private CohortRepository cohortRepository;
    @Mock private UserRepository userRepository;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private LessonProgressRepository lessonProgressRepository;
    @Mock private LessonRepository lessonRepository;

    @InjectMocks
    private EnrollmentService enrollmentService;

    private final AuthUser student = new AuthUser(STUDENT_ID, "student1@route.com", "Student 1", Role.STUDENT);

    // ---------- helpers ----------

    private Course course(Course prerequisite) {
        return Course.builder()
                .id(10L)
                .title("Spring Boot")
                .prerequisite(prerequisite)
                .build();
    }

    private Course prerequisiteCourse() {
        return Course.builder().id(PREREQ_COURSE_ID).title("Java Fundamentals").build();
    }

    private Cohort cohort(CohortStatus status, int capacity, Course course) {
        return Cohort.builder()
                .id(COHORT_ID)
                .name("Spring Boot - Feb 2027")
                .status(status)
                .capacity(capacity)
                .course(course)
                .build();
    }

    private void givenCohort(Cohort cohort) {
        when(cohortRepository.findById(COHORT_ID)).thenReturn(Optional.of(cohort));
    }

    private void givenSaveWorks() {
        when(userRepository.getReferenceById(STUDENT_ID))
                .thenReturn(User.builder().id(STUDENT_ID).fullName("Student 1").build());
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(invocation -> {
            Enrollment e = invocation.getArgument(0);
            ReflectionTestUtils.setField(e, "id", 100L);   // what the DB would do
            return e;
        });
    }

    private void assertNothingSaved() {
        verify(enrollmentRepository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    // ---------- success ----------

    @Test
    @DisplayName("enroll: all rules pass -> enrollment saved and EnrollmentConfirmed published")
    void enroll_success() {
        givenCohort(cohort(CohortStatus.OPEN, 30, course(null)));
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(false);
        when(enrollmentRepository.countByCohortIdAndStatus(COHORT_ID, EnrollmentStatus.ACTIVE)).thenReturn(3L);
        givenSaveWorks();

        enrollmentService.enroll(COHORT_ID, student);

        ArgumentCaptor<Enrollment> saved = ArgumentCaptor.forClass(Enrollment.class);
        verify(enrollmentRepository).save(saved.capture());
        assertThat(saved.getValue().getCohort().getId()).isEqualTo(COHORT_ID);
        assertThat(saved.getValue().getStudent().getId()).isEqualTo(STUDENT_ID);

        ArgumentCaptor<EnrollmentConfirmed> event = ArgumentCaptor.forClass(EnrollmentConfirmed.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue().enrollmentId()).isEqualTo(100L);
        assertThat(event.getValue().studentId()).isEqualTo(STUDENT_ID);
        assertThat(event.getValue().courseTitle()).isEqualTo("Spring Boot");
        assertThat(event.getValue().cohortName()).isEqualTo("Spring Boot - Feb 2027");
    }

    // ---------- rule 1 ----------

    @Test
    @DisplayName("rule 1: cohort is not OPEN -> 409 COHORT_NOT_OPEN")
    void enroll_cohortNotOpen() {
        givenCohort(cohort(CohortStatus.COMPLETED, 30, course(null)));

        assertThatThrownBy(() -> enrollmentService.enroll(COHORT_ID, student))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "COHORT_NOT_OPEN");

        assertNothingSaved();
    }

    // ---------- rule 2 ----------

    @Test
    @DisplayName("rule 2: already enrolled -> 409 ALREADY_ENROLLED")
    void enroll_alreadyEnrolled() {
        givenCohort(cohort(CohortStatus.OPEN, 30, course(null)));
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(true);

        assertThatThrownBy(() -> enrollmentService.enroll(COHORT_ID, student))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "ALREADY_ENROLLED");

        assertNothingSaved();
    }

    // ---------- rule 3 ----------

    @Test
    @DisplayName("rule 3: prerequisite not passed -> 422 PREREQUISITE_NOT_MET")
    void enroll_prerequisiteNotMet() {
        givenCohort(cohort(CohortStatus.OPEN, 30, course(prerequisiteCourse())));
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(false);
        when(enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatus(
                STUDENT_ID, PREREQ_COURSE_ID, EnrollmentStatus.PASSED)).thenReturn(false);

        assertThatThrownBy(() -> enrollmentService.enroll(COHORT_ID, student))
                .isInstanceOf(BusinessRuleException.class)
                .hasFieldOrPropertyWithValue("code", "PREREQUISITE_NOT_MET");

        assertNothingSaved();
    }

    @Test
    @DisplayName("rule 3: prerequisite passed -> enrollment allowed")
    void enroll_prerequisitePassed() {
        givenCohort(cohort(CohortStatus.OPEN, 30, course(prerequisiteCourse())));
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(false);
        when(enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatus(
                STUDENT_ID, PREREQ_COURSE_ID, EnrollmentStatus.PASSED)).thenReturn(true);
        when(enrollmentRepository.countByCohortIdAndStatus(COHORT_ID, EnrollmentStatus.ACTIVE)).thenReturn(0L);
        givenSaveWorks();

        enrollmentService.enroll(COHORT_ID, student);

        verify(enrollmentRepository).save(any(Enrollment.class));
        verify(eventPublisher).publishEvent(any(EnrollmentConfirmed.class));
    }

    // ---------- rule 4 ----------

    @Test
    @DisplayName("rule 4: no free seat -> 409 COHORT_FULL")
    void enroll_cohortFull() {
        givenCohort(cohort(CohortStatus.OPEN, 2, course(null)));
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(false);
        when(enrollmentRepository.countByCohortIdAndStatus(COHORT_ID, EnrollmentStatus.ACTIVE)).thenReturn(2L);

        assertThatThrownBy(() -> enrollmentService.enroll(COHORT_ID, student))
                .isInstanceOf(ConflictException.class)
                .hasFieldOrPropertyWithValue("code", "COHORT_FULL");

        assertNothingSaved();
    }

    // ---------- others ----------

    @Test
    @DisplayName("cohort does not exist -> 404")
    void enroll_cohortNotFound() {
        when(cohortRepository.findById(COHORT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.enroll(COHORT_ID, student))
                .isInstanceOf(NotFoundException.class);

        assertNothingSaved();
    }

    @Test
    @DisplayName("rule order: closed AND full cohort -> rule 1 wins (COHORT_NOT_OPEN)")
    void enroll_rulesAreCheckedInOrder() {
        givenCohort(cohort(CohortStatus.COMPLETED, 0, course(prerequisiteCourse())));

        assertThatThrownBy(() -> enrollmentService.enroll(COHORT_ID, student))
                .hasFieldOrPropertyWithValue("code", "COHORT_NOT_OPEN");

        // the later rules were never even asked
        verify(enrollmentRepository, never()).existsByStudentIdAndCohortId(anyLong(), anyLong());
        verify(enrollmentRepository, never()).countByCohortIdAndStatus(anyLong(), any());
        assertNothingSaved();
    }
}