# Route LMS

A small Learning Management System built as two Spring Boot services:

- **lms-service** (port 8080): users, courses, cohorts, enrollments, progress, assignments, grading, certificates and reports.
- **notification-service** (port 8081): stores in-app notifications sent by lms-service.

![CI](https://github.com/MohammedKhames/route-lms/actions/workflows/ci.yml/badge.svg)

## Tech stack

Java 21 · Spring Boot 4 · Spring Security (JWT, BCrypt) · Spring Data JPA / Hibernate 7 · Oracle 23ai Free · Redis · Bean Validation · Lombok · springdoc OpenAPI · JUnit 5 / Mockito / MockMvc · Docker / Docker Compose · GitHub Actions

## Run it

Requirements: Docker Desktop (Java 21 only if you want to run the services from an IDE).

```bash
git clone https://github.com/MohammedKhames/route-lms.git
cd route-lms
cp .env.example .env          # then put your own values in .env
docker compose up -d --build
```

The first start takes a few minutes because Oracle initialises its database.

| What | URL |
|---|---|
| lms-service API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| notification-service API | http://localhost:8081/api/v1/notifications |

Docker Compose runs lms-service with the `prod,demo` profiles. The `demo` profile seeds these accounts:

| Role | Email | Password |
|---|---|---|
| Admin | admin@route.com | admin123 |
| Instructor | instructor1@route.com | instructor123 |
| Instructor | instructor2@route.com | instructor123 |
| Student | student1@route.com … student5@route.com | student123 |

### Run the tests

```bash
docker compose up -d --wait oracle redis
cd lms-service && ./mvnw verify
cd ../notification-service && ./mvnw verify
```

## Architecture

```mermaid
flowchart LR
    Client([Client / Postman]) -->|JWT| LMS[lms-service :8080]
    Client -->|same JWT| NOTIF[notification-service :8081]
    LMS -->|schema LMS| ORA[(Oracle 23ai)]
    LMS -->|course cache| REDIS[(Redis)]
    LMS -->|POST /internal/notifications<br/>X-Internal-Key| NOTIF
    NOTIF -->|schema NOTIF| ORA
```

- **Database per service:** each service owns its own Oracle schema (`LMS` and `NOTIF`). `notifications.user_id` has no foreign key to `LMS.users`.
- **Shared JWT secret:** lms-service issues the token, both services validate it.
- **Service-to-service calls** carry a shared `X-Internal-Key` header, compared in constant time.

## ERD (lms-service)

![ERD](docs/erd.png)

## Endpoints

All paths start with `/api/v1`.

### lms-service

| Method | Path | Who |
|---|---|---|
| POST | `/auth/register` | public |
| POST | `/auth/login` | public |
| GET | `/users/me` | any user |
| POST | `/admin/users` | ADMIN (create instructor) |
| GET | `/courses` | any user (search `q`, `level`, `tag`, paging, `sort`) |
| GET | `/courses/{id}` | any user (cached in Redis) |
| POST | `/courses` | INSTRUCTOR, ADMIN |
| PUT | `/courses/{id}` | owner INSTRUCTOR, ADMIN |
| POST | `/courses/{id}/lessons` | owner INSTRUCTOR, ADMIN |
| PATCH | `/courses/{id}/publish` | owner INSTRUCTOR, ADMIN |
| PATCH | `/courses/{id}/archive` | owner INSTRUCTOR, ADMIN |
| POST | `/admin/cohorts` | ADMIN |
| PATCH | `/admin/cohorts/{id}/status` | ADMIN |
| POST | `/admin/cohorts/{id}/close` | ADMIN |
| GET | `/admin/cohorts/{id}/enrollments` | ADMIN, course INSTRUCTOR |
| POST | `/cohorts/{id}/enrollments` | STUDENT |
| DELETE | `/enrollments/{id}` | STUDENT (own) |
| GET | `/enrollments/me` | STUDENT |
| POST | `/enrollments/{id}/lessons/{lessonId}/complete` | STUDENT (own) |
| GET | `/cohorts/{id}/leaderboard` | enrolled STUDENT |
| POST | `/cohorts/{id}/assignments` | course INSTRUCTOR |
| POST | `/assignments/{id}/submissions` | enrolled STUDENT |
| PUT | `/submissions/{id}/grade` | course INSTRUCTOR |
| GET | `/submissions/{id}` | author, course INSTRUCTOR, ADMIN |
| GET | `/certificates/verify/{code}` | public |
| GET | `/admin/reports/cohorts` | ADMIN |

### notification-service

| Method | Path | Who |
|---|---|---|
| POST | `/internal/notifications` | lms-service only (`X-Internal-Key`) |
| GET | `/api/v1/notifications?unreadOnly=` | owner |
| GET | `/api/v1/notifications/unread-count` | owner |
| PATCH | `/api/v1/notifications/{id}/read` | owner (404 for anyone else) |

Errors always use one JSON shape: `{ timestamp, status, code, message, path }`.

## Questions

### 1. Is it safe to disable CSRF?

Yes, for this API. CSRF works because a browser automatically attaches **cookies** to a request that another site triggers. This API keeps no session and sets no auth cookie: the JWT travels in the `Authorization` header, which the browser never adds on its own, so a forged cross-site request arrives without credentials and gets `401`. CORS also only allows the configured origin. If the token were ever moved into a cookie, CSRF protection would have to be turned back on.

### 2. The N+1 problem

`GET /courses/{id}` returns the course with its instructor, lessons and tags, which are all `LAZY`. Loading them one by one ran **4 queries** per course. `CourseRepository.findDetailsById` now loads everything with one `JOIN FETCH` query. Lessons are a `Set` so joining two collections does not duplicate rows.

Both SQL logs (before and after) are in [docs/n-plus-one.md](docs/n-plus-one.md).

### 3. Why cache the course details but not the course list?

- A details entry has **one key** (`courses::{id}`), so when the course changes (update, new lesson, publish, archive) we evict exactly that key with `@CacheEvict`.
- The list depends on `q`, `level`, `tag`, `page`, `size` and `sort`. Almost every request is a different key, so the hit rate would be low, and one change to one course would make an unknown number of cached pages stale.
- The details call is also the expensive one (the multi-join above), and it is the page students open most.

Entries expire after 10 minutes as a safety net.

### 4. What happens when notification-service is down?

The user's action still succeeds. The notification is sent by a `@TransactionalEventListener`, so only **after** the transaction commits, from a virtual thread, with a 5-second timeout and at most 5 calls at the same time. If the call fails, lms-service logs a `WARN` and carries on; the enrollment, grade or certificate is already saved.

The cost is that this notification is lost: there is no retry. A production version would use an outbox table or a message broker so failed notifications are retried.

This is covered by `StudentJourneyIntegrationTest.enrollSucceedsWhenNotificationFails`.

## Design decisions

- **Course owner:** an INSTRUCTOR always owns the courses they create; an ADMIN creating a course passes `instructorId` to choose the owner.
- **404 instead of 403** for other users' submissions and notifications, so the API does not reveal that the resource exists.
- **Enrollment rules** are checked in a fixed order: cohort open, not already enrolled, prerequisite passed, free seat.
- **Late submissions** use the Strategy pattern (`REJECT_LATE`, `FIXED_PENALTY`) picked by a factory.
- **Certificates** are created with a Builder and get a random 8-character code from `SecureRandom`.
- **Hand-written `schema.sql`** with `ddl-auto: validate`, so Hibernate never changes the database.

## Testing

| Kind | Class | What it checks |
|---|---|---|
| Unit (TDD) | `GradeCalculatorTest` | grade and penalty maths |
| Unit (Mockito) | `EnrollmentServiceTest` | the 4 enrollment rules, their order, the success path |
| Web slice | `CourseControllerTest` | 400 / 401 / 403 / 201 for creating a course |
| Integration | `StudentJourneyIntegrationTest` | register → enroll → lesson → submit → grade → close → verify certificate, plus notification failure |

## Bonuses

- _List the bonus tasks you finished here._