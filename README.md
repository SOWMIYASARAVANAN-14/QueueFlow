# QueueFlow — Real-Time Appointment & Queue Management Platform

QueueFlow is a production-oriented, full-stack SaaS platform for appointment booking, live WebSocket queue tracking, staff operations, and analytics — designed for hospitals, banks, colleges, government service centres, and customer service centres.

## Problem Statement

Customers routinely face long waiting times, uncertainty around queue positions, double-booked appointments, and poor communication. QueueFlow replaces manual queues with a centralized platform that enforces conflict-free scheduling, allocates concurrency-safe queue tokens, broadcasts live updates over WebSockets, and tracks operational metrics in real time.

## Key Features

- **Role-Based Authentication & Security**: Stateless JWT auth, BCrypt hashing, logout token blacklisting (Redis), public registration locked to `CUSTOMER`, secure env-driven initial `ADMIN` bootstrap, profile & password management, and strict `@PreAuthorize` RBAC (`ADMIN`, `STAFF`, `CUSTOMER`).
- **Appointment Management**: Service catalog with category filtering, dynamic time-slot discovery, transactional booking with **pessimistic locking to prevent double booking**, past date/time prevention, rescheduling, cancellation cutoff rules, pagination, search, and booking history.
- **Real-Time Queue Management**: Concurrency-safe daily queue number generation (`queue_counters` with `SELECT ... FOR UPDATE`), live WebSocket/STOMP broadcasts (`/topic/queue/{date}`), `WAITING` / `SERVING` / `COMPLETED` / `SKIPPED` / `CANCELLED` lifecycle transitions, automatic position & wait-time recalculation, and approaching-turn alerts.
- **Dashboards & Analytics**: Real PostgreSQL-backed KPIs (total, today, waiting, serving, completed, skipped, cancelled, average wait time), 7-day trend area chart, peak-hours histogram, and service volume breakdown using Recharts.
- **Notifications**: Persistent in-app notifications pushed over WebSockets, scheduled appointment reminder polling, and a configurable SMTP email provider with graceful log fallback when SMTP credentials are absent.
- **Redis Caching**: Caches live queue boards, analytics summaries, and JWT revocation entries with fail-open degradation when Redis is unavailable.
- **OpenAPI / Swagger UI**: Interactive API docs at `/swagger-ui.html`.
- **Docker Compose & AWS Ready**: Multi-stage Dockerfiles, health checks, GitHub Actions CI/CD, Nginx reverse proxy with WebSocket upgrades, and Terraform IaC (`ap-south-1`).

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, JavaScript, HTML5, CSS3, React Router v7, Axios, `@stomp/stompjs`, Recharts, Lucide Icons, Vite 6 |
| Backend | Java 21, Spring Boot 3.5.7, Spring Security, Spring Data JPA / Hibernate, Bean Validation, JWT (`jjwt`), WebSocket / STOMP, Flyway, Springdoc OpenAPI, Actuator |
| Database & Cache | PostgreSQL 16, Redis 7 |
| Testing | JUnit 5, Mockito, Spring MockMvc, H2 (PostgreSQL mode), Vitest, React Testing Library |
| DevOps & Cloud | Docker, Docker Compose, Nginx, GitHub Actions, Terraform, AWS EC2, AWS RDS PostgreSQL, AWS S3, CloudWatch |

## Architecture Diagram

```mermaid
flowchart LR
    U[Customers / Staff / Admin] --> NG[Nginx Reverse Proxy / TLS]
    NG --> FE[React 19 SPA]
    NG -->|/api REST| API[Spring Boot 3.5 API]
    NG -->|/ws STOMP| API
    API -->|JPA + Flyway| DB[(PostgreSQL 16 / RDS)]
    API -->|Cache + JWT Blacklist| RD[(Redis 7)]
    API -->|Optional SMTP| MAIL[Email Provider]
    API -->|Logs / Metrics| CW[CloudWatch]
    API -.->|Optional Uploads| S3[(Amazon S3)]
    CI[GitHub Actions] -->|Build, Test & Docker| API
    CI -->|Test & Build| FE
```

## Folder Structure

```text
QueueFlow/
├── backend/                     # Java 21 / Spring Boot REST & WebSocket API
│   ├── src/main/java/com/queueflow/
│   │   ├── config/              # Security, CORS, WebSocket, OpenAPI, Admin Bootstrap
│   │   ├── controller/          # REST controllers
│   │   ├── dto/                 # Request/Response Java records
│   │   ├── entity/              # JPA entities & enums
│   │   ├── exception/           # GlobalExceptionHandler & custom API exceptions
│   │   ├── repository/          # Spring Data JPA repositories
│   │   ├── security/            # JWT service, filter, blacklist, entry points
│   │   └── service/             # Business logic, queue engine, cache, notifications
│   ├── src/main/resources/
│   │   ├── db/migration/        # Flyway SQL migrations (V1, V2, V3)
│   │   ├── application.properties
│   │   └── application-prod.properties
│   ├── src/test/                # JUnit 5, Mockito & MockMvc integration tests
│   └── Dockerfile
├── frontend/                    # React 19 + Vite SPA
│   ├── src/
│   │   ├── api/                 # Axios client & API modules
│   │   ├── components/          # Reusable UI, layout, modals, guards
│   │   ├── context/             # Auth, Toast, WebSocket providers
│   │   ├── pages/               # Public, Customer, Staff, Admin & Shared pages
│   │   └── test/                # Vitest + React Testing Library tests
│   ├── nginx.conf
│   └── Dockerfile
├── terraform/                   # AWS IaC (ap-south-1): VPC, EC2, RDS, S3, IAM, CloudWatch
├── docs/                        # API, Database, Architecture, Auth & Local Dev docs
├── .github/workflows/           # ci.yml & deploy-aws.yml
├── docker-compose.yml           # Full local stack (PostgreSQL, Redis, Backend, Frontend)
├── .env.example                 # Environment variable template
└── README.md
```

## Database Schema Overview

See full schema documentation in [docs/DATABASE.md](docs/DATABASE.md).

Core relational tables managed via Flyway (`V1`–`V3`):
- `roles` — Role reference table (`ADMIN`, `STAFF`, `CUSTOMER`)
- `app_users` — Users, BCrypt password hashes, role FK, department, active flag
- `service_offerings` — Services catalog with duration, slot capacity, fee, assigned staff
- `availabilities` — Weekly operating windows per service
- `appointments` — Bookings with unique `reference_code`, slot time, FKs, status & timestamps
- `queue_counters` — Row-locked daily sequence counter for concurrency-safe queue tokens
- `queue_entries` — Real-time queue position, status, estimated wait, optimistic lock version
- `notifications` — Persistent in-app/email notification log and read status

## Quick Start with Docker Compose

```bash
cp .env.example .env
# Edit .env with your local passwords and a 32+ character JWT_SECRET
# Optional: set ADMIN_BOOTSTRAP_ENABLED=true, ADMIN_BOOTSTRAP_EMAIL, ADMIN_BOOTSTRAP_PASSWORD

docker compose up --build -d
```

Accessible URLs:
- **Frontend**: <http://localhost:8081>
- **Backend API**: <http://localhost:8080/api>
- **Health Check**: <http://localhost:8080/api/health>
- **Swagger / OpenAPI UI**: <http://localhost:8080/swagger-ui.html>

> **Database safety:** Do **not** run `docker compose down -v` unless you intend to permanently erase local PostgreSQL data. Stop normally with `docker compose down`.

## Local Development (Without Docker)

See [docs/LOCAL_DEV.md](docs/LOCAL_DEV.md).

## Environment Variables

| Variable | Description | Default |
|---|---|---|
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | PostgreSQL credentials | `queueflow_db` / `postgres` / — |
| `DB_PASSWORD` | Backend DB password | Falls back to `POSTGRES_PASSWORD` |
| `REDIS_ENABLED` / `REDIS_HOST` / `REDIS_PORT` | Redis caching settings | `true` / `redis` / `6379` |
| `JWT_SECRET` | HMAC-SHA256 signing key (min 32 chars) | Dev fallback (override in prod!) |
| `JWT_EXPIRATION_MINUTES` | Access token TTL | `120` |
| `FRONTEND_URL` | Comma-separated CORS origins | `http://localhost:8081,http://localhost:5173` |
| `ADMIN_BOOTSTRAP_ENABLED` | Provision initial ADMIN on boot | `false` |
| `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD` | Initial ADMIN credentials | Empty |
| `MAIL_ENABLED` / `SMTP_HOST` / `SMTP_USERNAME` / `SMTP_PASSWORD` | Optional SMTP email notifications | `false` |
| `AWS_REGION` / `AWS_S3_ENABLED` / `AWS_S3_BUCKET` | Optional S3 file storage | `ap-south-1` / `false` |

## Key API Endpoints

Full contract and sample payloads: [docs/API.md](docs/API.md).

- **Auth**: `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`, `PUT /api/auth/me`, `POST /api/auth/change-password`
- **Services**: `GET /api/services`, `GET /api/services/{id}/slots?date=...`, `POST /api/services`, `PUT /api/services/{id}`, `PATCH /api/services/{id}/active`
- **Appointments**: `POST /api/appointments`, `GET /api/appointments/mine`, `GET /api/appointments/search`, `GET /api/appointments/{id}`, `PUT /api/appointments/{id}/reschedule`, `POST /api/appointments/{id}/cancel`
- **Queue**: `GET /api/queue/board?date=...`, `POST /api/queue/appointments/{id}/start`, `/complete`, `/skip`, `/recall`, `/cancel`
- **Analytics**: `GET /api/dashboard?date=...`, `GET /api/analytics/report?date=...`
- **Users (Admin)**: `GET /api/users`, `POST /api/users`, `PATCH /api/users/{id}/role`, `PATCH /api/users/{id}/status`
- **Notifications**: `GET /api/notifications`, `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `POST /api/notifications/read-all`

## Running Automated Tests

```bash
# Backend (JUnit 5 + Mockito + MockMvc)
cd backend && mvn test

# Frontend (Vitest + React Testing Library)
cd frontend && npm test
```

## CI/CD Pipelines

- `.github/workflows/ci.yml`: Runs on every push/PR — Java 21 build & tests, Node 22 install/test/build, Docker Compose config validation, and Docker image builds.
- `.github/workflows/deploy-aws.yml`: Manual `workflow_dispatch` deployment to EC2 in `ap-south-1` using GitHub Secrets (no hardcoded credentials).

## AWS Deployment (Terraform)

Full deployment and teardown instructions: [terraform/README.md](terraform/README.md).
Default region: **`ap-south-1`**.

## Screenshots

Add screenshots of your running deployment here:
- Landing Page & Live Queue Preview
- Customer Booking & Live Tracker
- Staff Queue Management Desk
- Admin Analytics Dashboard

## Future Enhancements

- SMS / WhatsApp notification provider plug-in
- Multi-branch / multi-tenant location support
- Printable kiosk ticket view & QR check-in
- Refresh-token rotation and OAuth2 SSO integration
