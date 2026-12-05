# KUET Connect — Integrated Alumni Networking & Career Development Platform

**KUET Connect** is a full-stack web application built for **Khulna University of Engineering & Technology (KUET)** to connect current students, verified alumni, and university administrators for professional networking, job & internship placement, university event management, and career knowledge sharing.

---

## 1. Project Overview & Objectives

- **Unified Campus Network:** Connects KUET students with verified alumni across departments and graduating batches.
- **Career Placement:** Enables verified alumni to post jobs/internships and review student applications with secure PDF resume uploads.
- **Events & Knowledge Sharing:** Supports university seminars, workshops, career fairs, official announcements, and alumni-authored career articles.
- **Engineering Rigor:** Demonstrates layered Spring Boot architecture, RBAC security, 8 GoF/enterprise design patterns, automated unit/integration testing, Docker containerization, GitHub Actions CI, and cloud deployment readiness.

---

## 2. Technology Stack

| Area | Technology |
|---|---|
| **Backend** | Java 21, Spring Boot 4.2.0, Spring Web MVC |
| **Database & ORM** | PostgreSQL 16, Spring Data JPA / Hibernate |
| **Security** | Spring Security, BCrypt Password Encoding, Method Security (`@PreAuthorize`) |
| **Frontend** | Thymeleaf, `thymeleaf-extras-springsecurity6`, Bootstrap 5.3.3, Bootstrap Icons, JavaScript |
| **Analytics Visualization** | Chart.js 4.4.3 |
| **Email** | Spring Mail / SMTP (`JavaMailSender`) |
| **Testing** | JUnit 5, Mockito, MockMvc |
| **Containerization & CI/CD** | Docker (Multi-stage), Docker Compose, GitHub Actions, Render (`render.yaml`) |

---

## 3. Features & Modules

1. **Authentication & User Management:** Student & Alumni registration, login/logout, BCrypt hashing, profile editing, password change, and Role-Based Access Control (RBAC).
2. **Alumni Profile & Directory:** Public/member-aware alumni directory with multi-criteria filtering (`name`, `department`, `passingYear`, `company`) and Admin-approved alumni verification workflow.
3. **Job & Internship Management:** Verified-alumni job posting, Strategy-pattern multi-filter search, student applications with cover letter & PDF resume upload (max 2 MiB, `%PDF` signature check), duplicate prevention (`409 Conflict`), status workflow, and application-aware deletion protection.
4. **Event Management:** Event creation (verified alumni & Admin), capacity & registration deadline validation, student/member registration & cancellation, and attendee management.
5. **Announcement & Career Knowledge Hub:** Categorized career posts (`DRAFT`/`PUBLISHED`), official pinned/published announcements, and Admin moderation.
6. **Notification Subsystem:** In-app database notifications + optional SMTP email delivery triggered asynchronously via domain events.
7. **Admin Dashboard & Analytics:** 16 live KPI cards, Chart.js department-wise alumni distribution & verification charts, user status management, and content moderation.

---

## 4. User Roles & Permissions

| Role | Key Permissions |
|---|---|
| **Guest** | Browse home page, public Alumni Directory, open Jobs, upcoming Events, published Knowledge Hub posts, and Announcements. |
| **Student (`ROLE_STUDENT`)** | All Guest access + Student Portal, apply to open jobs with PDF resume, track own applications, register/cancel for events, manage profile, view notifications. |
| **Alumni (`ROLE_ALUMNI`)** | Unverified: edit alumni profile & submit verification request. **Verified (`is_verified = true`):** post/manage jobs, review job applicants, create/manage events, publish Knowledge Hub articles. |
| **Admin (`ROLE_ADMIN`)** | Full moderation: approve/reject alumni verifications, manage users, manage all jobs/events/knowledge posts, publish announcements, view Admin Dashboard & Chart.js analytics. *(Cannot be registered publicly.)* |

---

## 5. Team Member Responsibilities

- **Member 01:** Authentication & User Management, Alumni Profile & Directory, Alumni Verification, Spring Security RBAC (`Singleton`, `Proxy`).
- **Member 02:** Job & Internship Management, Strategy Pattern Search/Filtering, Student Applications, Secure PDF Resume Storage (`Strategy`).
- **Member 03:** Event Management, Knowledge Hub, Announcements, Notification Subsystem & Email Integration (`Factory`, `Adapter`, `Bridge`, `Observer`).
- **Member 04:** Admin Dashboard UI, Chart.js Analytics, User & Content Moderation, Flyweight Pattern, Docker, Docker Compose, GitHub Actions CI/CD, Render Deployment & Documentation (`Flyweight`).

---

## 6. System Architecture & Directory Structure

### System Architecture Diagram

```mermaid
flowchart TD
    Browser["Browser (Thymeleaf + Bootstrap 5 + Chart.js)"] --> Security["Spring Security Filter Chain (BCrypt + RBAC + CSRF)"]
    Security --> Controllers["MVC & REST Controllers (7 REST + 16 MVC)"]
    Controllers --> Services["Service Layer (Business Logic + Design Patterns)"]
    Services --> Repositories["Spring Data JPA Repositories (11 Interfaces)"]
    Repositories --> PostgreSQL["PostgreSQL Database (11 Tables)"]
    Services --> FileStorage["LocalResumeStorageServiceImpl (/app/uploads/resumes)"]
    Services --> Events["ApplicationEventPublisher -> NotificationEventListener"]
    Events --> Channels["NotificationDispatcher (Database + SpringMailSenderAdapter)"]
```

### Project Directory Structure

```text
kuet-connect/
├── .github/workflows/ci.yml           # GitHub Actions CI (Build, Test, Docker check)
├── docs/
│   ├── API.md                         # Complete REST API reference
│   └── DESIGN_PATTERNS.md             # Evidence-backed documentation of all 8 patterns
├── src/main/java/com/kuet/kuet_connect/
│   ├── config/                        # SecurityConfig, PasswordEncoderConfig, DataInitializer
│   ├── controller/                    # 7 @RestController + 16 @Controller classes
│   ├── dto/                           # Request, Response, Filter, and Analytics DTOs
│   ├── entity/                        # 11 JPA entities + enums/
│   ├── event/                         # Domain events for Observer pattern
│   ├── exception/                     # GlobalExceptionHandler, JobExceptionHandler, custom exceptions
│   ├── repository/                    # 11 Spring Data JPA repositories
│   ├── security/                      # CustomUserDetails, CustomUserDetailsService, SecurityUtils
│   └── service/                       # Interfaces, impl/, strategy/, flyweight/, notification/
├── src/main/resources/
│   ├── static/                        # css/kuet-theme.css, images/kuet-logo.png, js/
│   ├── templates/                     # Thymeleaf views (admin/, alumni/, announcements/, auth/, events/, jobs/, knowledge/, notifications/, profile/, student/, fragments/)
│   ├── application.properties         # Local development configuration
│   └── application-prod.properties    # Production profile configuration
├── src/test/java/com/kuet/kuet_connect/ # 22 JUnit 5, Mockito & MockMvc test suites
├── Dockerfile                         # Multi-stage Java 21 container build
├── docker-compose.yml                 # App + PostgreSQL 16 orchestration
├── render.yaml                        # Render Blueprint deployment configuration
└── pom.xml                            # Maven build & dependencies
```

---

## 7. Database Overview & Entity Relationship Diagram

KUET Connect uses **PostgreSQL** with **11 tables** managed by Hibernate/JPA:
`users`, `roles`, `users_roles`, `alumni_profiles`, `alumni_verification_requests`, `jobs`, `job_applications`, `events`, `event_registrations`, `knowledge_posts`, `announcements`, `notifications`.

```mermaid
erDiagram
    USERS ||--o{ USERS_ROLES : has
    ROLES ||--o{ USERS_ROLES : assigned_to
    USERS ||--o| ALUMNI_PROFILES : owns
    USERS ||--o{ ALUMNI_VERIFICATION_REQUESTS : submits
    USERS ||--o{ JOBS : posts
    JOBS ||--o{ JOB_APPLICATIONS : receives
    USERS ||--o{ JOB_APPLICATIONS : applies
    USERS ||--o{ EVENTS : creates
    EVENTS ||--o{ EVENT_REGISTRATIONS : has
    USERS ||--o{ EVENT_REGISTRATIONS : registers
    USERS ||--o{ KNOWLEDGE_POSTS : authors
    USERS ||--o{ ANNOUNCEMENTS : publishes
    USERS ||--o{ NOTIFICATIONS : receives

    USERS {
        bigint id PK
        string full_name
        string email UK
        string student_id UK
        string department
        string status
    }
    ALUMNI_PROFILES {
        bigint id PK
        bigint user_id FK
        integer passing_year
        string current_company
        boolean is_verified
    }
    JOBS {
        bigint id PK
        bigint posted_by_user_id FK
        string title
        string employment_type
        date application_deadline
        string status
    }
    JOB_APPLICATIONS {
        bigint id PK
        bigint job_id FK
        bigint student_id FK
        string resume_stored_name
        string status
    }
    EVENTS {
        bigint id PK
        bigint created_by_user_id FK
        string event_type
        integer max_capacity
        string status
    }
    EVENT_REGISTRATIONS {
        bigint id PK
        bigint event_id FK
        bigint user_id FK
        string status
    }
```

---

## 8. UML & Sequence Diagrams

### Core Class Diagram (Domain & Patterns)

```mermaid
classDiagram
    class JobServiceImpl {
        +createJob(JobRequestDto) JobResponseDto
        +searchJobs(JobSearchFilterDto, Pageable) Page
        +deleteJob(Long) void
    }
    class JobSearchStrategyContext {
        -List~JobFilterStrategy~ strategies
        +buildSpecification(JobSearchFilterDto) Specification
    }
    class JobFilterStrategy {
        <<interface>>
        +supports(JobSearchFilterDto) boolean
        +buildSpecification(JobSearchFilterDto) Specification
    }
    class NotificationEventListener {
        +onJobApplicationSubmitted(JobApplicationSubmittedEvent) void
        +onEventRegistrationChanged(EventRegistrationEvent) void
    }
    class NotificationFactory {
        +createJobApplicationReceivedNotification(Job, User) Notification
        +createEventRegistrationNotification(Event, User, RegistrationStatus) Notification
    }
    class NotificationDispatcher {
        <<abstract>>
        #List~NotificationChannel~ channels
        +dispatch(Notification) void
    }
    class DepartmentMetadataFlyweightFactory {
        -ConcurrentMap cache
        +getDepartmentMetadata(String) DepartmentMetadataFlyweight
    }

    JobServiceImpl --> JobSearchStrategyContext
    JobSearchStrategyContext o-- JobFilterStrategy
    NotificationEventListener --> NotificationFactory
    NotificationEventListener --> NotificationDispatcher
```

### Authentication Sequence Diagram

```mermaid
sequenceDiagram
    actor User
    participant Browser
    participant SecurityFilter as Spring Security FilterChain
    participant UserDetailsSvc as CustomUserDetailsService
    participant DB as PostgreSQL

    User->>Browser: Submit email & password (POST /login)
    Browser->>SecurityFilter: Form Login + CSRF Token
    SecurityFilter->>UserDetailsSvc: loadUserByUsername(email)
    UserDetailsSvc->>DB: findByEmail(email)
    DB-->>UserDetailsSvc: User + Roles
    UserDetailsSvc-->>SecurityFilter: CustomUserDetails
    SecurityFilter->>SecurityFilter: Verify BCrypt password & UserStatus
    SecurityFilter-->>Browser: 302 Redirect to / (JSESSIONID cookie)
```

### Job Application Sequence Diagram

```mermaid
sequenceDiagram
    actor Student
    participant Controller as JobApplicationRestController
    participant Service as JobApplicationServiceImpl
    participant Storage as LocalResumeStorageServiceImpl
    participant Repo as JobApplicationRepository
    participant Events as NotificationEventListener

    Student->>Controller: POST /api/jobs/{jobId}/applications (coverLetter + PDF)
    Controller->>Service: submitApplication(jobId, coverLetter, resume)
    Service->>Repo: existsByJobIdAndStudentId(jobId, studentId)
    Repo-->>Service: false
    Service->>Storage: store(resume) [<=2MB, .pdf, %PDF check]
    Storage-->>Service: StoredResume (UUID filename)
    Service->>Repo: saveAndFlush(JobApplication)
    Service->>Events: publish JobApplicationSubmittedEvent
    Events-->>Service: In-app + optional email notification dispatched
    Controller-->>Student: 201 Created (JobApplicationResponseDto)
```

### Event Registration Sequence Diagram

```mermaid
sequenceDiagram
    actor Member
    participant Controller as EventRestController
    participant Service as EventRegistrationServiceImpl
    participant Repo as EventRegistrationRepository
    participant Events as NotificationEventListener

    Member->>Controller: POST /api/events/{id}/register
    Controller->>Service: registerForEvent(id)
    Service->>Service: Validate status=UPCOMING, deadline, maxCapacity
    Service->>Repo: save(EventRegistration)
    Service->>Events: publish EventRegistrationEvent(REGISTERED)
    Controller-->>Member: 201 Created (EventRegistrationResponseDto)
```

### Notification Workflow

```mermaid
flowchart LR
    DomainSvc["Domain Service (Verification / JobApp / EventReg)"] -->|"publishEvent()"| Publisher["ApplicationEventPublisher"]
    Publisher -->|"Observer"| Listener["NotificationEventListener"]
    Listener -->|"Factory"| Factory["NotificationFactory"]
    Factory --> Dispatcher["MultiChannelNotificationDispatcher (Bridge)"]
    Dispatcher --> DbChan["DatabaseNotificationChannel"]
    Dispatcher --> EmailChan["EmailNotificationChannel"]
    EmailChan --> Adapter["SpringMailSenderAdapter (Adapter)"]
```

### CI/CD Deployment Workflow

```mermaid
flowchart LR
    Dev["Feature Branch PR -> develop / main"] --> CI["GitHub Actions (.github/workflows/ci.yml)"]
    CI --> Tests["PostgreSQL 16 Service + ./mvnw test -B"]
    Tests --> Package["./mvnw package -DskipTests"]
    Package --> DockerCheck["docker build -t kuet-connect:ci ."]
    DockerCheck -->|"Merge to main + CI Passed"| Render["Render Blueprint (render.yaml + Dockerfile)"]
```

---

## 9. REST API & Design Pattern Documentation

- **REST API Reference:** See [docs/API.md](docs/API.md) for all 7 `@RestController` endpoints, DTO schemas, authorization rules, and HTTP status codes.
- **Design Pattern Documentation:** See [docs/DESIGN_PATTERNS.md](docs/DESIGN_PATTERNS.md) for class-level mappings of all 8 patterns (`Singleton`, `Proxy`, `Strategy`, `Factory`, `Adapter`, `Bridge`, `Observer`, `Flyweight`).

---

## 10. Local Installation, Database & Execution

### Prerequisites
- **Java 21** (JDK 21)
- **PostgreSQL 16+** (running on `localhost:5432` with database `kuet_connect`)
- **Docker & Docker Compose** *(optional, for containerized execution)*

### Local Setup (Maven Wrapper)
1. Clone the repository and create the PostgreSQL database `kuet_connect`.
2. Configure `src/main/resources/application.properties` (or override via environment variables):
   - `SPRING_DATASOURCE_URL` (default `jdbc:postgresql://localhost:5432/kuet_connect`)
   - `SPRING_DATASOURCE_USERNAME`
   - `SPRING_DATASOURCE_PASSWORD`
3. Run the application:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
4. Open `http://localhost:8081` in your browser.

### Testing Instructions
Run the complete unit and integration test suite (requires PostgreSQL running):
```powershell
.\mvnw.cmd clean test
```
Build the executable JAR:
```powershell
.\mvnw.cmd package -DskipTests
```

---

## 11. Docker & Docker Compose Instructions

Build and start the Spring Boot app + PostgreSQL 16 stack:
```powershell
docker compose up --build
```
Useful commands:
```powershell
docker compose up -d --build   # Run in detached mode
docker compose logs -f app     # Stream application logs
docker compose down            # Stop containers (preserves volumes)
```
Persistent named volumes configured in [docker-compose.yml](docker-compose.yml):
- `postgres_data`: Persists PostgreSQL database data (`/var/lib/postgresql/data`).
- `uploads_data`: Persists uploaded PDF resumes (`/app/uploads`).

---

## 12. Environment Variables & Production Deployment (Render)

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | Set to `prod` to load `application-prod.properties` |
| `SPRING_DATASOURCE_URL` | Production PostgreSQL JDBC URL (`jdbc:postgresql://<host>:5432/kuet_connect`) |
| `SPRING_DATASOURCE_USERNAME` | Production PostgreSQL username |
| `SPRING_DATASOURCE_PASSWORD` | Production PostgreSQL password (secret) |
| `PORT` | HTTP port injected by Render/Railway (default `8081`) |
| `JPA_DDL_AUTO` | Set `update` for initial empty DB creation, then `validate` |
| `APP_UPLOAD_RESUME_DIR` | Resume storage path (default `/app/uploads/resumes`) |
| `APP_NOTIFICATION_EMAIL_ENABLED` | `true` or `false` (default `false`) |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | Optional SMTP credentials (stored only in platform environment settings) |

### Render Blueprint Deployment
[render.yaml](render.yaml) configures a Docker-based Render Web Service (`kuet-connect`) and managed PostgreSQL (`kuet-connect-db`) deploying from `main`.
1. Push/merge to `main` and connect the repository in Render via **New + → Blueprint**.
2. Set `SPRING_DATASOURCE_URL` using Render's internal DB host (`jdbc:postgresql://<internal-host>:5432/kuet_connect`) and set `JPA_DDL_AUTO=update` for the initial deploy, then switch back to `validate`.
3. Enable **Auto-Deploy: After CI Checks Pass** so production deploys only after `.github/workflows/ci.yml` succeeds.
*(Note: Free Render web services use an ephemeral filesystem; attach a persistent disk on a paid plan if long-term resume storage is required across redeploys.)*

---

## 13. Git Workflow

- **Branches:** `main` (production), `develop` (integration), and `feature/*` / `docs/*` branches.
- **Rules:** No direct pushes to `main`; all changes flow through Pull Requests with peer review and passing GitHub Actions CI.

---

## 14. Development Demo Credentials

> **Development Environment Only:** These accounts are seeded by `DataInitializer` for local testing and demonstration. Change or disable sample seeding before public production use.

| Role | Email | Password |
|---|---|---|
| **Admin** | `admin@kuet.ac.bd` | `admin123` |
| **Verified Alumni** | `alumni.sample@kuet.ac.bd` | `alumni123` |
| **Student** | `sadman.2007002@stud.kuet.ac.bd` | `student123` |

---

## 15. Contributors

- **KUET Connect Development Team (4 Members)** — Khulna University of Engineering & Technology (KUET).

