# KUET Connect — Implemented Design Patterns

This document maps all **eight** software design patterns implemented in **KUET Connect** to their exact packages, classes, runtime behavior, trade-offs, and test evidence.

---

## Summary Matrix

| # | Pattern | Module / Scope | Primary Classes / Interfaces |
|---|---|---|---|
| 1 | **Singleton** | Platform-wide (Spring IoC) | `@Service`, `@Repository`, `@Component` beans (e.g., `SecurityUtils`, `JobServiceImpl`) |
| 2 | **Proxy** | Security & Transactions | Spring Security `@PreAuthorize` AOP proxy (`SecurityConfig`), Spring `@Transactional` proxy |
| 3 | **Strategy** | Member 02 — Job Search | `JobFilterStrategy`, 5 concrete filter strategies, `JobSearchStrategyContext` |
| 4 | **Factory** | Member 03 — Notifications | `NotificationFactory` |
| 5 | **Adapter** | Member 03 — Email Delivery | `EmailPort`, `SpringMailSenderAdapter` |
| 6 | **Bridge** | Member 03 — Notification Channels | `NotificationDispatcher`, `MultiChannelNotificationDispatcher`, `NotificationChannel`, `DatabaseNotificationChannel`, `EmailNotificationChannel` |
| 7 | **Observer** | Member 03 — Domain Events | `NotificationEventListener` + Spring `ApplicationEventPublisher` & domain event records |
| 8 | **Flyweight** | Member 04 — Admin Analytics | `DepartmentMetadataFlyweight`, `DepartmentMetadataFlyweightFactory` |

---

## 1. Singleton Pattern
- **Problem / Context:** Shared stateless services, repositories, security helpers, and caches (such as `DepartmentMetadataFlyweightFactory`) must exist as a single shared instance per application context to avoid redundant object creation and preserve consistent in-memory state.
- **Implementation Mapping:** Managed by Spring's default `singleton` bean scope across `com.kuet.kuet_connect.service.impl.*`, `com.kuet.kuet_connect.repository.*`, `com.kuet.kuet_connect.security.SecurityUtils`, and `com.kuet.kuet_connect.config.PasswordEncoderConfig` (`@Bean PasswordEncoder`).
- **How It Works:** Spring IoC instantiates one instance per bean definition at startup and injects that shared reference via constructor injection.
- **Trade-offs:** Beans must remain stateless (or thread-safe like `ConcurrentHashMap` in `DepartmentMetadataFlyweightFactory`).
- **Evidence:** `KuetConnectApplicationTests`, `DepartmentMetadataFlyweightFactoryTest`.

## 2. Proxy Pattern
- **Problem / Context:** Cross-cutting concerns—role/ownership authorization checks and database transaction boundaries—must be enforced transparently around business methods without cluttering domain logic.
- **Implementation Mapping:**
  - `SecurityConfig` (`@EnableWebSecurity`, `@EnableMethodSecurity`) + `@PreAuthorize` annotations on controllers (`JobRestController`, `JobApplicationRestController`, `EventRestController`, `KnowledgeHubRestController`, `AdminAnalyticsRestController`, `AlumniExclusiveController`).
  - `@Transactional` on service implementations (`JobServiceImpl`, `JobApplicationServiceImpl`, `EventRegistrationServiceImpl`, `UserServiceImpl`).
- **How It Works:** Spring generates dynamic AOP proxies wrapping controller and service beans. Before a method executes, the security proxy evaluates SpEL expressions (e.g., `@securityUtils.isCurrentAlumniVerified()`), and the transaction proxy opens/commits/rolls back the JPA transaction.
- **Trade-offs:** Self-invocation within the same class bypasses the proxy; therefore, `@Transactional` and `@PreAuthorize` are placed on public entry-point methods.
- **Evidence:** `JobSecurityAndAdminAuthorizationTests`, `JobManagementIntegrationTests`, `AdminAnalyticsIntegrationTests`.

## 3. Strategy Pattern
- **Problem / Context:** Job & internship search supports arbitrary combinations of optional criteria (`keyword`, `location`, `employmentType`, `company`, `status`, `activeOnly`). Hardcoding nested `if/else` query logic in `JobServiceImpl` would violate the Open/Closed Principle.
- **Implementation Mapping (`com.kuet.kuet_connect.service.strategy`):**
  - **Strategy Interface:** `JobFilterStrategy` (`boolean supports(JobSearchFilterDto)`, `Specification<Job> buildSpecification(JobSearchFilterDto)`)
  - **Concrete Strategies:** `KeywordFilterStrategy`, `LocationFilterStrategy`, `EmploymentTypeFilterStrategy`, `CompanyFilterStrategy`, `StatusAndDeadlineFilterStrategy`
  - **Context:** `JobSearchStrategyContext` (injects `List<JobFilterStrategy>`)
- **How It Works:** `JobSearchStrategyContext.buildSpecification(filter)` filters all injected strategies where `supports(filter)` is `true`, maps each to a JPA `Specification<Job>`, and combines them via Spring Data JPA 4.x `Specification.allOf(specs)` before executing `jobRepository.findAll(spec, pageable)`.
- **Trade-offs:** Slightly more classes, but adding a new filter criterion only requires adding one `@Component` implementing `JobFilterStrategy`.
- **Evidence:** `JobSearchStrategyTest`, `JobManagementIntegrationTests.searchFilteringAndPagination`.

## 4. Factory Pattern
- **Problem / Context:** Different platform events (alumni verification approval/rejection, new job application, job application status change, event registration/cancellation) require distinct `NotificationType`, titles, messages, and reference URLs.
- **Implementation Mapping:** `com.kuet.kuet_connect.service.notification.NotificationFactory`.
- **How It Works:** Exposes dedicated creation methods (`createAlumniVerificationNotification`, `createJobApplicationReceivedNotification`, `createJobApplicationStatusNotification`, `createEventRegistrationNotification`) that encapsulate construction and formatting of `Notification` entities.
- **Trade-offs:** Centralizes creation logic in one place; adding a new notification event only requires adding a factory method.
- **Evidence:** `NotificationPatternAndServiceTest`.

## 5. Adapter Pattern
- **Problem / Context:** The notification subsystem should not depend directly on Spring's `JavaMailSender` API or fail when SMTP is disabled/unconfigured in local or CI environments.
- **Implementation Mapping (`com.kuet.kuet_connect.service.notification`):**
  - **Target Interface:** `EmailPort` (`sendEmail(String to, String subject, String body)`)
  - **Adapter:** `SpringMailSenderAdapter` (wraps `ObjectProvider<JavaMailSender>`)
- **How It Works:** `SpringMailSenderAdapter` translates `EmailPort.sendEmail(...)` calls into `SimpleMailMessage` dispatches via `JavaMailSender`, and gracefully logs/skips when `app.notification.email.enabled=false` or no mail sender bean is configured.
- **Trade-offs:** Adds an extra interface layer, which makes unit testing and swapping mail providers straightforward.
- **Evidence:** `NotificationPatternAndServiceTest`, `SpringMailSenderAdapter`.

## 6. Bridge Pattern
- **Problem / Context:** Notification dispatching logic needs to vary independently from delivery channels (database persistence vs. SMTP email), allowing new channels to be added without changing callers.
- **Implementation Mapping (`com.kuet.kuet_connect.service.notification`):**
  - **Abstraction:** `NotificationDispatcher` (abstract)
  - **Refined Abstraction:** `MultiChannelNotificationDispatcher`
  - **Implementor Interface:** `NotificationChannel` (`deliver(Notification)`)
  - **Concrete Implementors:** `DatabaseNotificationChannel`, `EmailNotificationChannel`
- **How It Works:** `MultiChannelNotificationDispatcher` holds a `List<NotificationChannel>` injected by Spring and delegates `dispatch(notification)` to every registered channel implementation.
- **Trade-offs:** Indirection across abstraction/implementor, offset by clean decoupling between dispatch orchestration and channel transport.
- **Evidence:** `NotificationPatternAndServiceTest`.

## 7. Observer Pattern
- **Problem / Context:** Member 01 (alumni verification), Member 02 (job applications & status updates), and Member 03 (event registrations) should trigger notifications without tightly coupling their core services to `NotificationService` or email delivery.
- **Implementation Mapping:**
  - **Event Classes (`com.kuet.kuet_connect.event`):** `AlumniVerificationStatusChangedEvent`, `JobApplicationSubmittedEvent`, `JobApplicationStatusChangedEvent`, `EventRegistrationEvent`
  - **Observer (`com.kuet.kuet_connect.service.notification`):** `NotificationEventListener` (`@EventListener` methods)
- **How It Works:** Domain services publish immutable event records via Spring's `ApplicationEventPublisher`. `NotificationEventListener` observes each event, constructs the `Notification` via `NotificationFactory`, and dispatches it via `NotificationDispatcher`.
- **Trade-offs:** Asynchronous/decoupled flow makes execution indirect; tracing relies on event listener mappings.
- **Evidence:** `NotificationPatternAndServiceTest`.

## 8. Flyweight Pattern
- **Problem / Context:** Admin analytics and department breakdowns repeatedly reference static, immutable metadata (department full name, engineering faculty, chart color) for KUET departments (`CSE`, `EEE`, `ECE`, `BME`, `ME`, `IPE`, `TE`, `LE`, `MSE`, `CE`, `URP`, `BECM`).
- **Implementation Mapping (`com.kuet.kuet_connect.service.flyweight`):**
  - **Flyweight (Immutable):** `DepartmentMetadataFlyweight` (Java `record` storing intrinsic `code`, `fullName`, `faculty`, `chartColor`)
  - **Flyweight Factory:** `DepartmentMetadataFlyweightFactory` (`ConcurrentHashMap<String, DepartmentMetadataFlyweight>` cache)
- **How It Works:** `AdminDashboardServiceImpl` requests metadata via `getDepartmentMetadata(code)`. Identical normalized codes always return the exact same cached immutable `DepartmentMetadataFlyweight` instance, combined with extrinsic per-department alumni counts (`totalAlumni`, `verifiedAlumni`, `unverifiedAlumni`).
- **Trade-offs:** Pre-cached metadata stays in memory for the app lifetime (negligible for ~13 KUET departments).
- **Evidence:** `DepartmentMetadataFlyweightFactoryTest`, `AdminDashboardServiceTest`, `AdminAnalyticsIntegrationTests`.

