package com.route.lms.journey;

import com.jayway.jsonpath.JsonPath;
import com.route.lms.common.notification.NotificationClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs against the real app (Oracle + Redis from docker compose) with only the
 * NotificationClient mocked. Not @Transactional on purpose: the notification
 * listeners run AFTER_COMMIT, so every request must really commit.
 */
@SpringBootTest
@AutoConfigureMockMvc
class StudentJourneyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationClient notificationClient;

    private record OpenCohort(String instructorToken, String adminToken,
                              long cohortId, String cohortName, String courseTitle, long lessonId) {
    }

    private record Student(long id, String token) {
    }

    // =====================================================================
    // Test 1: the whole journey
    // =====================================================================

    @Test
    @DisplayName("journey: enroll -> lesson -> submit -> grade -> close -> verified certificate, with 3 notifications")
    void fullStudentJourney() throws Exception {
        String run = suffix();
        OpenCohort setup = openCohort(run);
        Student student = registerStudent(run);

        // 1) enroll (only while the cohort is OPEN)
        long enrollmentId = postForId("/api/v1/cohorts/" + setup.cohortId() + "/enrollments",
                student.token(), null, 201);
        verify(notificationClient).enrollmentConfirmed(student.id(), setup.courseTitle(), setup.cohortName());

        // 2) the cohort starts: lessons and submissions are allowed from now on
        send(patch("/api/v1/admin/cohorts/" + setup.cohortId() + "/status"), setup.adminToken(), """
                { "status": "IN_PROGRESS" }
                """, 200);

        // 3) complete a lesson
        send(post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + setup.lessonId() + "/complete"),
                student.token(), null, 200);

        // 4) instructor creates an assignment due next month
        String assignmentTitle = "Final Project " + run;
        long assignmentId = postForId("/api/v1/cohorts/" + setup.cohortId() + "/assignments",
                setup.instructorToken(), """
                        {
                          "title": "%s",
                          "description": "Build something",
                          "maxScore": 100,
                          "dueAt": "%s",
                          "latePolicy": "REJECT_LATE"
                        }
                        """.formatted(assignmentTitle, LocalDateTime.now().plusMonths(1).withNano(0)), 201);

        // 5) student submits
        long submissionId = postForId("/api/v1/assignments/" + assignmentId + "/submissions",
                student.token(), """
                        { "content": "https://github.com/student/final-project" }
                        """, 201);

        // 6) instructor grades 85 -> on time, so final score 85
        send(put("/api/v1/submissions/" + submissionId + "/grade"), setup.instructorToken(), """
                { "score": 85, "feedback": "Great work" }
                """, 200);

        ArgumentCaptor<BigDecimal> finalScore = ArgumentCaptor.forClass(BigDecimal.class);
        verify(notificationClient).submissionGraded(eq(student.id()), eq(assignmentTitle), finalScore.capture());
        assertThat(finalScore.getValue()).isEqualByComparingTo("85");

        // 7) admin closes the cohort -> certificate
        send(post("/api/v1/admin/cohorts/" + setup.cohortId() + "/close"), setup.adminToken(), null, 200);

        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(notificationClient).certificateIssued(eq(student.id()), eq(setup.courseTitle()), code.capture());
        assertThat(code.getValue()).isNotBlank();

        // 8) anyone (no token) can verify the certificate
        mockMvc.perform(get("/api/v1/certificates/verify/" + code.getValue()))
                .andExpect(status().isOk());
    }

    // =====================================================================
    // Test 2: notification-service failing must not break enrollment
    // =====================================================================

    @Test
    @DisplayName("enroll still succeeds when sending the notification fails")
    void enrollSucceedsWhenNotificationFails() throws Exception {
        doThrow(new RuntimeException("notification-service is down"))
                .when(notificationClient).enrollmentConfirmed(anyLong(), anyString(), anyString());

        String run = suffix();
        OpenCohort setup = openCohort(run);
        Student student = registerStudent(run);

        String enrollUrl = "/api/v1/cohorts/" + setup.cohortId() + "/enrollments";

        // the call is still 201 ...
        send(post(enrollUrl), student.token(), null, 201);
        // ... the notification was attempted ...
        verify(notificationClient).enrollmentConfirmed(student.id(), setup.courseTitle(), setup.cohortName());
        // ... and the enrollment really was committed: a second try says ALREADY_ENROLLED
        mockMvc.perform(post(enrollUrl).header("Authorization", student.token()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_ENROLLED"));
    }

    // =====================================================================
    // helpers
    // =====================================================================

    /** Unique per run, so the test can run many times against the same database. */
    private String suffix() {
        return String.valueOf(System.currentTimeMillis());
    }

    private OpenCohort openCohort(String run) throws Exception {
        String instructorToken = login("instructor1@route.com", "instructor123");
        String adminToken = login("admin@route.com", "admin123");

        String courseTitle = "Journey Course " + run;
        long courseId = postForId("/api/v1/courses", instructorToken, """
                {
                  "title": "%s",
                  "description": "Course created by the integration test",
                  "level": "BEGINNER",
                  "tags": ["test"]
                }
                """.formatted(courseTitle), 201);

        long lessonId = postForId("/api/v1/courses/" + courseId + "/lessons", instructorToken, """
                { "title": "Lesson 1", "content": "Hello", "orderIndex": 1, "durationMinutes": 30 }
                """, 201);

        send(patch("/api/v1/courses/" + courseId + "/publish"), instructorToken, null, 200);

        String cohortName = "Journey Cohort " + run;
        long cohortId = postForId("/api/v1/admin/cohorts", adminToken, """
                {
                  "courseId": %d,
                  "name": "%s",
                  "startDate": "%s",
                  "endDate": "%s",
                  "capacity": 10
                }
                """.formatted(courseId, cohortName,
                LocalDate.now().plusDays(1), LocalDate.now().plusMonths(3)), 201);

        return new OpenCohort(instructorToken, adminToken, cohortId, cohortName, courseTitle, lessonId);
    }

    private Student registerStudent(String run) throws Exception {
        String email = "journey" + run + "@test.com";
        String password = "Student123";

        long id = postForId("/api/v1/auth/register", null, """
                {
                  "fullName": "Journey Student",
                  "email": "%s",
                  "password": "%s",
                  "phone": "01012345678"
                }
                """.formatted(email, password), 201);

        return new Student(id, login(email, password));
    }

    private String login(String email, String password) throws Exception {
        String json = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s", "password": "%s" }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.accessToken");
    }

    /** Sends a request, checks the status and returns the response body. */
    private String send(MockHttpServletRequestBuilder request, String token, String body, int expectedStatus)
            throws Exception {
        if (token != null) {
            request.header("Authorization", token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
    }

    private long postForId(String url, String token, String body, int expectedStatus) throws Exception {
        Number id = JsonPath.read(send(post(url), token, body, expectedStatus), "$.id");
        return id.longValue();
    }
}