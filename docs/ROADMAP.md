# QueueFlow Roadmap

- [x] Appointment creation, rescheduling, cancellation, and date-based listing
- [x] Concurrency-safe queue number allocation (`queue_counters` + pessimistic lock)
- [x] Double-booking prevention & slot capacity enforcement
- [x] Real-time WebSocket / STOMP queue updates
- [x] JWT authentication, logout blacklist, BCrypt hashing & RBAC (`ADMIN`, `STAFF`, `CUSTOMER`)
- [x] Secure environment-driven initial `ADMIN` bootstrap
- [x] Service catalog & weekly availability schedules
- [x] Flyway database migrations (`V1`–`V3`) with PostgreSQL indexes
- [x] Redis caching with fail-open fallback
- [x] In-app notifications, scheduled reminders & configurable SMTP provider
- [x] Real PostgreSQL-backed dashboards & Recharts analytics
- [x] Swagger / OpenAPI documentation
- [x] Automated backend (JUnit 5/Mockito/MockMvc) & frontend (Vitest/RTL) tests
- [x] Docker Compose stack (PostgreSQL, Redis, Backend, Frontend/Nginx)
- [x] GitHub Actions CI & AWS deployment workflow
- [x] AWS Terraform infrastructure (`ap-south-1`, VPC, EC2, RDS, S3, IAM, CloudWatch)
