package com.route.lms.common.config;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.course.entity.*;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.TagRepository;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@Profile({"dev", "demo"})
@RequiredArgsConstructor
public class DevDataSeeder {

    private static final String ADMIN_EMAIL = "admin@route.com";

    private final UserRepository userRepository;
    private final TagRepository tagRepository;
    private final CourseRepository courseRepository;
    private final CohortRepository cohortRepository;
    private final PasswordEncoder passwordEncoder;

    @PostConstruct
    public void seed() {
        if (userRepository.existsByEmail(ADMIN_EMAIL)) {
            log.info("Seed data already present, skipping");
            return;
        }

        log.info("Seeding dev data...");

        // ===== Users: 1 admin + 2 instructors + 5 students =====
        userRepository.save(user("System Admin", ADMIN_EMAIL, "admin123", Role.ADMIN));
        User ahmed = userRepository.save(user("Ahmed Hassan", "instructor1@route.com", "instructor123", Role.INSTRUCTOR));
        User sara = userRepository.save(user("Sara Mahmoud", "instructor2@route.com", "instructor123", Role.INSTRUCTOR));
        for (int i = 1; i <= 5; i++) {
            userRepository.save(user("Student " + i, "student" + i + "@route.com", "student123", Role.STUDENT));
        }

        // ===== Tags =====
        Tag java = tagRepository.save(Tag.builder().name("java").build());
        Tag spring = tagRepository.save(Tag.builder().name("spring").build());
        Tag database = tagRepository.save(Tag.builder().name("database").build());

        // ===== Courses (3 lessons each) =====
        Course javaFundamentals = course(
                "Java Fundamentals",
                "Variables, control flow, OOP and collections in modern Java.",
                CourseLevel.BEGINNER, ahmed, null, Set.of(java),
                List.of("Getting Started with Java", "Object-Oriented Programming", "Collections and Streams"));

        course("Spring Boot",
                "Build REST APIs with Spring Boot, Spring Data JPA and Spring Security.",
                CourseLevel.INTERMEDIATE, ahmed, javaFundamentals, Set.of(java, spring),
                List.of("Spring Core and Dependency Injection", "REST Controllers", "Spring Data JPA"));

        course("Oracle SQL",
                "Relational design, SQL queries, joins and indexes on Oracle Database.",
                CourseLevel.BEGINNER, sara, null, Set.of(database),
                List.of("Tables and Constraints", "SELECT and Joins", "Indexes and Views"));

        // ===== 1 open cohort =====
        cohortRepository.save(Cohort.builder()
                .course(javaFundamentals)
                .name("Java Fundamentals - Feb 2027")
                .startDate(LocalDate.of(2027, 2, 1))
                .endDate(LocalDate.of(2027, 4, 30))
                .capacity(30)
                .build());

        log.info("Dev data seeded: 8 users, 3 courses, 1 cohort");
    }

    private User user(String fullName, String email, String rawPassword, Role role) {
        return User.builder()
                .fullName(fullName)
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .role(role)
                .build();
    }

    private Course course(String title, String description, CourseLevel level, User instructor,
                          Course prerequisite, Set<Tag> tags, List<String> lessonTitles) {
        Course course = Course.builder()
                .title(title)
                .description(description)
                .level(level)
                .status(CourseStatus.PUBLISHED)
                .instructor(instructor)
                .prerequisite(prerequisite)
                .tags(new HashSet<>(tags))
                .build();

        for (int i = 0; i < lessonTitles.size(); i++) {
            course.addLesson(Lesson.builder()
                    .title(lessonTitles.get(i))
                    .content("Content of lesson: " + lessonTitles.get(i))
                    .orderIndex(i + 1)
                    .durationMinutes(30 + i * 15)
                    .build());
        }

        return courseRepository.save(course);
    }
}