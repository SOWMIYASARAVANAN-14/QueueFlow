# QueueFlow Architecture Guide

## System Architecture

QueueFlow follows a clean layered architecture on the backend and a modular role-based SPA architecture on the frontend.

### Backend Layers
1. **Controller Layer** — Validates incoming DTOs, enforces `@PreAuthorize` RBAC, documents endpoints with OpenAPI annotations.
2. **Service Layer** — Owns business rules, database transactions, pessimistic locks, Redis caching, notifications, and WebSocket event dispatch.
3. **Repository Layer** — Spring Data JPA interfaces with parameterized JPQL queries, pagination, and pessimistic lock queries.
4. **Entity Layer** — Normalized relational model mapped strictly to Flyway-managed PostgreSQL tables.
5. **DTO Layer** — Immutable Java records ensuring JPA entities and password hashes are never exposed in API responses.
6. **Security Layer** — Stateless JWT filter chain, BCrypt encoder, Redis-backed logout blacklist, JSON 401/403 handlers.
7. **Exception Layer** — Centralized `GlobalExceptionHandler` returning consistent `ApiErrorResponse` payloads.

### Real-Time Queue Flow
1. Customer books an appointment -> transaction locks service + queue counter -> writes `appointments` + `queue_entries`.
2. Backend recalculates positions & estimated wait times from active `WAITING` entries and service durations.
3. Backend invalidates Redis board/analytics cache keys for that date.
4. Backend publishes a `QueueEventMessage` to `/topic/queue/{date}` and `/topic/queue/{serviceId}/{date}`.
5. Connected Customer, Staff, and Admin dashboards update instantly without polling or manual refresh.

### Notification Delivery Strategy
Every booking confirmation, cancellation, reschedule, approaching-turn alert, serving call, completion notice, and scheduled reminder is saved in `notifications` and pushed over WebSockets when a user is linked. Email delivery uses `ConfigurableEmailProvider`:
- When `MAIL_ENABLED=true` and `SMTP_HOST` is set, emails are sent via SMTP.
- When SMTP is unconfigured, messages are cleanly logged (`EMAIL_LOG_FALLBACK`) so the application starts and operates reliably in local and CI environments.
