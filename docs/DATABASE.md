# QueueFlow Database Schema Documentation

Schema migrations are managed automatically by **Flyway** (`backend/src/main/resources/db/migration/`).
Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate`.

## Migrations

1. **`V1__baseline_schema.sql`** — Baseline MVP tables (`app_users`, `appointments`). Uses `CREATE TABLE IF NOT EXISTS` so existing databases are never overwritten.
2. **`V2__queueflow_platform_schema.sql`** — Adds `roles`, `service_offerings`, `availabilities`, `queue_counters`, `queue_entries`, `notifications`, extends `app_users` and `appointments` with nullable/defaulted columns, foreign keys, and performance indexes.
3. **`V3__seed_reference_data.sql`** — Seeds roles (`ADMIN`, `STAFF`, `CUSTOMER`), 6 realistic service offerings, Mon–Sat availability windows (`09:00`–`17:00`), and backfills `queue_entries` / `queue_counters` for any pre-existing appointments.

## Entity Relationship Summary

```mermaid
erDiagram
    ROLES ||--o{ APP_USERS : classifies
    APP_USERS ||--o{ APPOINTMENTS : books
    APP_USERS ||--o{ SERVICE_OFFERINGS : assigned_staff
    SERVICE_OFFERINGS ||--o{ AVAILABILITIES : defines_hours
    SERVICE_OFFERINGS ||--o{ APPOINTMENTS : booked_for
    APPOINTMENTS ||--|| QUEUE_ENTRIES : tracks
    SERVICE_OFFERINGS ||--o{ QUEUE_ENTRIES : belongs_to
    APP_USERS ||--o{ NOTIFICATIONS : receives
    APPOINTMENTS ||--o{ NOTIFICATIONS : triggers
```

## Concurrency Control

- **Queue Number Generation**: `queue_counters` holds `(appointment_date, service_key, last_number)` with a `UNIQUE` constraint. `QueueService.allocateNextQueueNumber` acquires a **pessimistic write lock (`SELECT ... FOR UPDATE`)** inside a `@Transactional` boundary so concurrent bookings never receive duplicate tokens.
- **Double-Booking Prevention**: `AppointmentService.create` locks the target `service_offerings` row (`PESSIMISTIC_WRITE`), checks `existsDuplicateBooking`, and verifies `countActiveBookingsForSlot < capacity` inside the same database transaction.
- **Optimistic Locking**: `queue_entries` includes a `@Version` column to detect lost concurrent updates.

## Key Indexes

- `appointments`: `(appointment_date)`, `(appointment_date, status)`, `(user_id, appointment_date)`, `(staff_id, appointment_date)`, `(service_id, appointment_date, appointment_time)`, `(email)`
- `queue_entries`: `(queue_date, status)`, `(service_id, queue_date, queue_number)`, `(queue_date, queue_number)`
- `notifications`: `(user_id, read_status)`, `(appointment_id)`, `(created_at)`
- `app_users`: `(role)`, `(active)`
