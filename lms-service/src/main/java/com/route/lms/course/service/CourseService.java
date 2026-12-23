package com.route.lms.course.service;

import com.route.lms.common.exception.BusinessRuleException;
import com.route.lms.common.exception.ConflictException;
import com.route.lms.common.exception.NotFoundException;
import com.route.lms.common.security.AuthUser;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.CourseResponse;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Tag;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.TagRepository;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;
    private final TagRepository tagRepository;
    private final UserRepository userRepository;

    @Transactional
    public CourseResponse create(CourseRequest request, AuthUser currentUser) {
        String title = request.title().trim();
        if (courseRepository.existsByTitle(title)) {
            throw new ConflictException("COURSE_TITLE_EXISTS", "A course with this title already exists");
        }

        Course course = Course.builder()
                .title(title)
                .description(request.description())
                .level(request.level())
                .instructor(resolveInstructor(request, currentUser))
                .prerequisite(resolvePrerequisite(request.prerequisiteId(), null))
                .tags(resolveTags(request.tags()))
                .build();

        Course saved = courseRepository.save(course);
        log.info("Course {} created by user {}", saved.getId(), currentUser.id());
        return CourseResponse.from(saved);
    }

    @Transactional
    public CourseResponse update(Long id, CourseRequest request, AuthUser currentUser) {
        Course course = findCourse(id);
        checkCanManage(course, currentUser);

        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ConflictException("COURSE_ARCHIVED", "An archived course cannot be updated");
        }

        String title = request.title().trim();
        if (courseRepository.existsByTitleAndIdNot(title, id)) {
            throw new ConflictException("COURSE_TITLE_EXISTS", "A course with this title already exists");
        }

        course.setTitle(title);
        course.setDescription(request.description());
        course.setLevel(request.level());
        course.setPrerequisite(resolvePrerequisite(request.prerequisiteId(), id));
        course.setTags(resolveTags(request.tags()));

        log.info("Course {} updated by user {}", id, currentUser.id());
        return CourseResponse.from(course);
    }

    // ===== helpers =====

    Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Course not found"));
    }

    void checkCanManage(Course course, AuthUser currentUser) {
        boolean isAdmin = currentUser.role() == Role.ADMIN;
        boolean isOwner = course.getInstructor().getId().equals(currentUser.id());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("Only the course instructor or an admin can manage this course");
        }
    }

    private User resolveInstructor(CourseRequest request, AuthUser currentUser) {
        if (currentUser.role() == Role.INSTRUCTOR) {
            return userRepository.getReferenceById(currentUser.id());
        }

        if (request.instructorId() == null) {
            throw new BusinessRuleException("INSTRUCTOR_REQUIRED",
                    "An admin must provide instructorId when creating a course");
        }
        User instructor = userRepository.findById(request.instructorId())
                .orElseThrow(() -> new NotFoundException("Instructor not found"));
        if (instructor.getRole() != Role.INSTRUCTOR) {
            throw new BusinessRuleException("INVALID_INSTRUCTOR", "The selected user is not an instructor");
        }
        return instructor;
    }

    private Course resolvePrerequisite(Long prerequisiteId, Long currentCourseId) {
        if (prerequisiteId == null) {
            return null;
        }
        if (prerequisiteId.equals(currentCourseId)) {
            throw new BusinessRuleException("INVALID_PREREQUISITE", "A course cannot be its own prerequisite");
        }
        return courseRepository.findById(prerequisiteId)
                .orElseThrow(() -> new NotFoundException("Prerequisite course not found"));
    }

    private Set<Tag> resolveTags(List<String> names) {
        Set<Tag> tags = new HashSet<>();
        if (names == null) {
            return tags;
        }
        for (String raw : names) {
            String name = raw.trim().toLowerCase(Locale.ROOT);
            Tag tag = tagRepository.findByName(name)
                    .orElseGet(() -> tagRepository.save(Tag.builder().name(name).build()));
            tags.add(tag);
        }
        return tags;
    }
}