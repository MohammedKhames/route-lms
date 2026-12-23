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
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.dto.LessonResponse;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.exception.BadRequestException;
import com.route.lms.course.dto.CourseSummaryResponse;
import com.route.lms.course.entity.CourseLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

@Slf4j
@Service
@RequiredArgsConstructor

public class CourseService {
    private static final int MAX_PAGE_SIZE = 50;
    private final CourseRepository courseRepository;
    private final TagRepository tagRepository;
    private final UserRepository userRepository;
    private final LessonRepository lessonRepository;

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

    @CacheEvict(cacheNames = "courses", key = "#id")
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


    @CacheEvict(cacheNames = "courses", key = "#courseId")
    @Transactional
    public LessonResponse addLesson(Long courseId, LessonRequest request, AuthUser currentUser) {
        Course course = findCourse(courseId);
        checkCanManage(course, currentUser);

        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ConflictException("COURSE_ARCHIVED", "Lessons cannot be added to an archived course");
        }
        if (lessonRepository.existsByCourseIdAndOrderIndex(courseId, request.orderIndex())) {
            throw new ConflictException("DUPLICATE_ORDER_INDEX",
                    "A lesson with orderIndex " + request.orderIndex() + " already exists in this course");
        }

        Lesson lesson = Lesson.builder()
                .title(request.title().trim())
                .content(request.content())
                .orderIndex(request.orderIndex())
                .durationMinutes(request.durationMinutes())
                .build();
        course.addLesson(lesson);

        Lesson saved = lessonRepository.save(lesson);
        log.info("Lesson {} added to course {}", saved.getId(), courseId);
        return LessonResponse.from(saved);
    }

    @CacheEvict(cacheNames = "courses", key = "#courseId")
    @Transactional
    public CourseResponse publish(Long courseId, AuthUser currentUser) {
        Course course = findCourse(courseId);
        checkCanManage(course, currentUser);

        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException("INVALID_COURSE_STATUS", "Only a DRAFT course can be published");
        }
        if (!lessonRepository.existsByCourseId(courseId)) {
            throw new BusinessRuleException("COURSE_HAS_NO_LESSONS",
                    "A course needs at least one lesson before it can be published");
        }

        course.setStatus(CourseStatus.PUBLISHED);
        log.info("Course {} published", courseId);
        return CourseResponse.from(course);
    }

    @CacheEvict(cacheNames = "courses", key = "#courseId")
    @Transactional
    public CourseResponse archive(Long courseId, AuthUser currentUser) {
        Course course = findCourse(courseId);
        checkCanManage(course, currentUser);

        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ConflictException("INVALID_COURSE_STATUS", "Only a PUBLISHED course can be archived");
        }

        course.setStatus(CourseStatus.ARCHIVED);
        log.info("Course {} archived", courseId);
        return CourseResponse.from(course);
    }


    @Transactional(readOnly = true)
    public PageResponse<CourseSummaryResponse> list(String q, CourseLevel level, String tag,
                                                    int page, int size, String sort) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        Sort sorting = switch (sort) {
            case "title" -> Sort.by("title").ascending();
            case "newest" -> Sort.by("createdAt").descending();
            default -> throw new BadRequestException("INVALID_SORT", "sort must be 'title' or 'newest'");
        };

        String titlePattern = (q == null || q.isBlank())
                ? null
                : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        String tagName = (tag == null || tag.isBlank())
                ? null
                : tag.trim().toLowerCase(Locale.ROOT);

        Page<CourseSummaryResponse> result = courseRepository
                .search(CourseStatus.PUBLISHED, titlePattern, level, tagName,
                        PageRequest.of(safePage, safeSize, sorting))
                .map(CourseSummaryResponse::from);

        return PageResponse.from(result);
    }


    @Cacheable(cacheNames = "courses", key = "#id")
    @Transactional(readOnly = true)
    public CourseResponse getById(Long id) {
        Course course = courseRepository.findDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Course not found"));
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