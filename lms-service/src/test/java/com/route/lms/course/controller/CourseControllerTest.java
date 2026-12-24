package com.route.lms.course.controller;

import com.route.lms.common.security.AuthUser;
import com.route.lms.common.security.JwtService;
import com.route.lms.common.security.SecurityConfig;
import com.route.lms.common.security.SecurityErrorHandler;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.service.CourseService;
import com.route.lms.user.entity.Role;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.route.lms.common.security.CorsProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@WebMvcTest(CourseController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
@EnableConfigurationProperties(CorsProperties.class)
class CourseControllerTest {

    private static final String URL = "/api/v1/courses";

    private static final String VALID_BODY = """
            {
              "title": "Docker Basics",
              "description": "Containers from zero",
              "level": "BEGINNER",
              "tags": ["docker", "devops"]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourseService courseService;

    @MockitoBean
    private JwtService jwtService;

    /** Logs a user in for one request, exactly the way JwtAuthenticationFilter would. */
    private RequestPostProcessor as(Long id, Role role) {
        AuthUser user = new AuthUser(id, role.name().toLowerCase() + "@route.com", "Test " + role, role);
        return authentication(new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }

    // ---------- 401 ----------

    @Test
    @DisplayName("401: no token")
    void create_withoutToken_returns401() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verify(courseService, never()).create(any(), any());
    }

    @Test
    @DisplayName("401: invalid / expired token")
    void create_withInvalidToken_returns401() throws Exception {
        when(jwtService.parseToken("broken-token")).thenThrow(new JwtException("bad signature"));

        mockMvc.perform(post(URL)
                        .header("Authorization", "Bearer broken-token")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verify(courseService, never()).create(any(), any());
    }

    // ---------- 403 ----------

    @Test
    @DisplayName("403: a STUDENT cannot create a course")
    void create_asStudent_returns403() throws Exception {
        mockMvc.perform(post(URL).with(as(9L, Role.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());

        verify(courseService, never()).create(any(), any());
    }

    // ---------- 400 ----------

    @Test
    @DisplayName("400: blank title and missing level -> VALIDATION_FAILED")
    void create_withMissingFields_returns400() throws Exception {
        String body = """
                { "title": "", "description": "Containers from zero" }
                """;

        mockMvc.perform(post(URL).with(as(2L, Role.INSTRUCTOR))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verify(courseService, never()).create(any(), any());
    }

    @Test
    @DisplayName("400: title shorter than 3 characters")
    void create_withShortTitle_returns400() throws Exception {
        String body = """
                { "title": "ab", "description": "Containers from zero", "level": "BEGINNER" }
                """;

        mockMvc.perform(post(URL).with(as(2L, Role.INSTRUCTOR))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    @DisplayName("400: broken JSON -> MALFORMED_REQUEST")
    void create_withMalformedJson_returns400() throws Exception {
        mockMvc.perform(post(URL).with(as(2L, Role.INSTRUCTOR))
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"title\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    // ---------- 201 ----------

    @Test
    @DisplayName("201: an INSTRUCTOR with a valid body reaches the service as himself")
    void create_asInstructor_returns201() throws Exception {
        mockMvc.perform(post(URL).with(as(2L, Role.INSTRUCTOR))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated());

        ArgumentCaptor<CourseRequest> request = ArgumentCaptor.forClass(CourseRequest.class);
        ArgumentCaptor<AuthUser> user = ArgumentCaptor.forClass(AuthUser.class);
        verify(courseService).create(request.capture(), user.capture());

        assertThat(request.getValue().title()).isEqualTo("Docker Basics");
        assertThat(request.getValue().tags()).containsExactly("docker", "devops");
        assertThat(user.getValue().id()).isEqualTo(2L);
        assertThat(user.getValue().role()).isEqualTo(Role.INSTRUCTOR);
    }

    @Test
    @DisplayName("201: an ADMIN can create a course too")
    void create_asAdmin_returns201() throws Exception {
        mockMvc.perform(post(URL).with(as(1L, Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated());
    }
}