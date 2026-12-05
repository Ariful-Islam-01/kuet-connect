# KUET Connect — REST API Reference

This document catalogs all implemented `@RestController` endpoints in **KUET Connect**. All paths, parameters, DTOs, authorization rules, and HTTP status codes are derived directly from the Spring Boot controllers and `SecurityConfig`.

> **Authentication & CSRF Note:**
> KUET Connect uses Spring Security session-based form login (`POST /login` with `email` and `password`) and CSRF protection. State-changing requests (`POST`, `PUT`, `PATCH`, `DELETE`) require a valid CSRF token and authenticated session cookie (`JSESSIONID`).

---

## Summary of REST Controllers (7 Controllers)

| # | Controller | Base Path | Module |
|---|---|---|---|
| 1 | `AlumniRestController` | `/api/alumni` | Member 01 — Alumni Directory & Verification |
| 2 | `JobRestController` | `/api/jobs` | Member 02 — Job & Internship Postings |
| 3 | `JobApplicationRestController` | `/api/jobs/{jobId}/applications`, `/api/applications` | Member 02 — Job Applications & Resumes |
| 4 | `EventRestController` | `/api/events` | Member 03 — Events & Registrations |
| 5 | `KnowledgeHubRestController` | `/api/knowledge`, `/api/announcements` | Member 03 — Knowledge Hub & Announcements |
| 6 | `NotificationRestController` | `/api/notifications` | Member 03 — Notifications |
| 7 | `AdminAnalyticsRestController` | `/api/admin/analytics` | Member 04 — Admin Analytics |

---

## Standard Error Responses

Handled by `GlobalExceptionHandler` and `JobExceptionHandler`:

- **400 Bad Request** (Validation or business-rule violation):
```json
{
  "timestamp": "2026-12-05T12:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Application deadline cannot be in the past."
}
```
- **400 Bad Request** (`MethodArgumentNotValidException`):
```json
{
  "timestamp": "2026-12-05T12:00:00",
  "status": 400,
  "errors": {
    "title": "Job title is required"
  }
}
```
- **403 Forbidden** (`AccessDeniedException`):
```json
{
  "timestamp": "2026-12-05T12:00:00",
  "status": 403,
  "error": "Forbidden",
  "message": "You are not authorized to manage this job posting."
}
```
- **404 Not Found** (`ResourceNotFoundException`) / **409 Conflict** (`DuplicateApplicationException`).

---

## 1. Alumni Directory & Verification (`AlumniRestController`)

| Method | Endpoint | Purpose | Auth / Role | Status Codes |
|---|---|---|---|---|
| `GET` | `/api/alumni` | Search & paginate alumni profiles | Public (`permitAll`) | `200 OK` |
| `GET` | `/api/alumni/{id}` | Get single alumni public profile | Public (`permitAll`) | `200 OK`, `404` |
| `GET` | `/api/alumni/departments` | List supported KUET department codes | Public (`permitAll`) | `200 OK` |
| `GET` | `/api/alumni/verification-status` | Get current alumni's verification status | `ROLE_ALUMNI` | `200 OK`, `401`, `403` |

### `GET /api/alumni`
- **Query Params:** `name` (String), `department` (String), `passingYear` (Integer), `company` (String), `verifiedOnly` (Boolean, default `true`), `page` (int, default `0`), `size` (int, default `10`).
- **Response:** `Page<AlumniPublicResponseDto>` (contact fields are masked for unauthenticated guests or based on `PrivacyLevel`).

### `GET /api/alumni/verification-status`
- **Response (`200 OK`):**
```json
{
  "status": "APPROVED",
  "verified": true,
  "studentId": "1607001",
  "submittedAt": "2026-12-01T10:15:00",
  "rejectionReason": ""
}
```

---

## 2. Job & Internship Postings (`JobRestController`)

| Method | Endpoint | Purpose | Auth / Role | Status Codes |
|---|---|---|---|---|
| `GET` | `/api/jobs` | Search & paginate jobs using Strategy Pattern | Public (`permitAll`) | `200 OK` |
| `GET` | `/api/jobs/{id}` | Get single job details | Public (`permitAll`) | `200 OK`, `404` |
| `POST` | `/api/jobs` | Create a new job posting | Verified `ROLE_ALUMNI` | `201 Created`, `400`, `403` |
| `PUT` | `/api/jobs/{id}` | Update a job posting | Job Owner or `ROLE_ADMIN` | `200 OK`, `400`, `403`, `404` |
| `PATCH` | `/api/jobs/{id}/close` | Close a job posting (`status = CLOSED`) | Job Owner or `ROLE_ADMIN` | `200 OK`, `403`, `404` |
| `DELETE` | `/api/jobs/{id}` | Delete a job (blocked if applications exist) | Job Owner or `ROLE_ADMIN` | `204 No Content`, `400`, `403`, `404` |
| `GET` | `/api/jobs/my-posts` | List jobs posted by current alumni | `ROLE_ALUMNI` | `200 OK`, `403` |

### `GET /api/jobs`
- **Query Params:** `keyword`, `location`, `employmentType` (`FULL_TIME`, `PART_TIME`, `INTERNSHIP`, `CONTRACT`, `REMOTE`), `company`, `status` (`OPEN`, `CLOSED`), `activeOnly` (Boolean, default `true`), `page` (default `0`), `size` (default `10`).

### `POST /api/jobs` & `PUT /api/jobs/{id}`
- **Request Body (`JobRequestDto`):**
```json
{
  "title": "Junior Java & Spring Boot Developer",
  "description": "Develop RESTful microservices using Java 21 and PostgreSQL.",
  "companyName": "Brain Station 23",
  "location": "Dhaka, Bangladesh",
  "employmentType": "FULL_TIME",
  "salaryInfo": "55,000 - 70,000 BDT/month",
  "applicationDeadline": "2026-12-31"
}
```
- **Response (`201 Created` / `200 OK` — `JobResponseDto`):** Includes `id`, `title`, `description`, `companyName`, `location`, `employmentType`, `employmentTypeDisplay`, `salaryInfo`, `applicationDeadline`, `status`, `expired`, `postedById`, `postedByName`, `postedByDepartment`, `createdAt`, `updatedAt`.

---

## 3. Job Applications & Resumes (`JobApplicationRestController`)

| Method | Endpoint | Purpose | Auth / Role | Status Codes |
|---|---|---|---|---|
| `POST` | `/api/jobs/{jobId}/applications` | Submit application with PDF resume | `ROLE_STUDENT` | `201 Created`, `400`, `403`, `404`, `409 Conflict` |
| `GET` | `/api/jobs/{jobId}/applications` | List applications for a job | Job Owner or `ROLE_ADMIN` | `200 OK`, `403`, `404` |
| `GET` | `/api/applications/my` | List current student's applications | `ROLE_STUDENT` | `200 OK`, `403` |
| `PATCH` | `/api/applications/{applicationId}/status` | Transition application status | Job Owner or `ROLE_ADMIN` | `200 OK`, `400`, `403`, `404` |
| `GET` | `/api/applications/{applicationId}/resume` | Download PDF resume | Applicant, Job Owner, or `ROLE_ADMIN` | `200 OK` (`application/pdf`), `403`, `404` |

### `POST /api/jobs/{jobId}/applications`
- **Content-Type:** `multipart/form-data`
- **Parts:** `coverLetter` (required String), `resume` (required PDF file, max 2 MiB / `2,097,152` bytes, `.pdf` extension, `application/pdf`, `%PDF` signature).

### `PATCH /api/applications/{applicationId}/status`
- **Request Body (`ApplicationStatusUpdateDto`):**
```json
{
  "status": "SHORTLISTED"
}
```
- **Allowed Transitions:**
  - `PENDING` → `REVIEWED`, `SHORTLISTED`, `ACCEPTED`, `REJECTED`
  - `REVIEWED` → `SHORTLISTED`, `ACCEPTED`, `REJECTED`
  - `SHORTLISTED` → `ACCEPTED`, `REJECTED`
  - `ACCEPTED` / `REJECTED` → Terminal (no further transitions)

---

## 4. Events & Registrations (`EventRestController`)

| Method | Endpoint | Purpose | Auth / Role | Status Codes |
|---|---|---|---|---|
| `GET` | `/api/events` | Search & paginate events | Public (`permitAll`) | `200 OK` |
| `GET` | `/api/events/{id}` | Get single event details | Public (`permitAll`) | `200 OK`, `404` |
| `POST` | `/api/events` | Create a new event | Verified `ROLE_ALUMNI` or `ROLE_ADMIN` | `201 Created`, `400`, `403` |
| `PUT` | `/api/events/{id}` | Update an event | Creator or `ROLE_ADMIN` | `200 OK`, `400`, `403`, `404` |
| `PATCH` | `/api/events/{id}/cancel` | Cancel an event | Creator or `ROLE_ADMIN` | `200 OK`, `403`, `404` |
| `DELETE` | `/api/events/{id}` | Delete an event | Creator or `ROLE_ADMIN` | `204 No Content`, `403`, `404` |
| `GET` | `/api/events/my-events` | List events created by current user | `ROLE_ALUMNI` or `ROLE_ADMIN` | `200 OK`, `403` |
| `POST` | `/api/events/{id}/register` | Register for an event | Authenticated | `201 Created`, `400`, `404` |
| `POST` | `/api/events/{id}/cancel-registration` | Cancel own event registration | Authenticated | `200 OK`, `400`, `404` |
| `GET` | `/api/events/my-registrations` | List current user's event registrations | Authenticated | `200 OK` |
| `GET` | `/api/events/{id}/registrations` | List attendees for an event | Creator or `ROLE_ADMIN` | `200 OK`, `403`, `404` |

- **`GET /api/events` Query Params:** `keyword`, `eventType` (`SEMINAR`, `WORKSHOP`, `WEBINAR`, `NETWORKING`, `CAREER_FAIR`, `REUNION`, `OTHER`), `status` (`UPCOMING`, `COMPLETED`, `CANCELLED`), `upcomingOnly` (default `true`), `page` (default `0`), `size` (default `10`).

---

## 5. Knowledge Hub & Announcements (`KnowledgeHubRestController`)

### Knowledge Hub (`/api/knowledge`)
| Method | Endpoint | Purpose | Auth / Role | Status Codes |
|---|---|---|---|---|
| `GET` | `/api/knowledge` | Search published knowledge posts | Public (`permitAll`) | `200 OK` |
| `GET` | `/api/knowledge/{id}` | Get single knowledge post | Public (`permitAll`) | `200 OK`, `404` |
| `POST` | `/api/knowledge` | Create a knowledge post | Verified `ROLE_ALUMNI` or `ROLE_ADMIN` | `201 Created`, `400`, `403` |
| `PUT` | `/api/knowledge/{id}` | Update a knowledge post | Author or `ROLE_ADMIN` | `200 OK`, `400`, `403`, `404` |
| `PATCH` | `/api/knowledge/{id}/publish` | Publish a draft post | Author or `ROLE_ADMIN` | `200 OK`, `403`, `404` |
| `PATCH` | `/api/knowledge/{id}/unpublish` | Revert a post to `DRAFT` | Author or `ROLE_ADMIN` | `200 OK`, `403`, `404` |
| `DELETE` | `/api/knowledge/{id}` | Delete a knowledge post | Author or `ROLE_ADMIN` | `204 No Content`, `403`, `404` |
| `GET` | `/api/knowledge/my-posts` | List current user's posts | `ROLE_ALUMNI` or `ROLE_ADMIN` | `200 OK`, `403` |

- **`GET /api/knowledge` Query Params:** `keyword`, `category` (`CAREER_ADVICE`, `INTERVIEW_PREP`, `ALUMNI_STORY`, `INDUSTRY_INSIGHTS`, `CAMPUS_NEWS`, `GENERAL`), `page`, `size`.

### Announcements (`/api/announcements`)
| Method | Endpoint | Purpose | Auth / Role | Status Codes |
|---|---|---|---|---|
| `GET` | `/api/announcements` | List published announcements | Public (`permitAll`) | `200 OK` |
| `GET` | `/api/announcements/{id}` | Get single announcement | Public (`permitAll`) | `200 OK`, `404` |
| `POST` | `/api/announcements` | Create an announcement | `ROLE_ADMIN` | `201 Created`, `400`, `403` |
| `PATCH` | `/api/announcements/{id}/publish` | Publish an announcement | `ROLE_ADMIN` | `200 OK`, `403`, `404` |

---

## 6. Notifications (`NotificationRestController`)

| Method | Endpoint | Purpose | Auth / Role | Status Codes |
|---|---|---|---|---|
| `GET` | `/api/notifications` | List current user's notifications | Authenticated | `200 OK` |
| `GET` | `/api/notifications/unread-count` | Get unread notification count | Authenticated | `200 OK` |
| `PATCH` | `/api/notifications/{id}/read` | Mark one notification as read | Authenticated (Recipient) | `204 No Content`, `403`, `404` |
| `PATCH` | `/api/notifications/read-all` | Mark all notifications as read | Authenticated | `204 No Content` |

---

## 7. Admin Analytics (`AdminAnalyticsRestController`)

| Method | Endpoint | Purpose | Auth / Role | Status Codes |
|---|---|---|---|---|
| `GET` | `/api/admin/analytics/departments` | Department-wise alumni distribution & verification stats | `ROLE_ADMIN` | `200 OK`, `403` |

- **Response (`200 OK` — `DepartmentAnalyticsResponseDto`):** Contains `totalAlumni`, `verifiedAlumni`, `unverifiedAlumni`, `departments` (list of `DepartmentAlumniAnalyticsDto` enriched with Flyweight `departmentName`, `faculty`, `chartColor`), `chartLabels`, and `chartColors`.

