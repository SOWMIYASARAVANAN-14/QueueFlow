-- QueueFlow V2 Platform Schema
-- Extends existing tables backward-compatibly and introduces roles, services,
-- availability schedules, concurrency-safe queue counters, queue entries, and notifications.

CREATE TABLE IF NOT EXISTS roles (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(20)  NOT NULL,
    description VARCHAR(200) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_roles_name UNIQUE (name)
);

-- Extend app_users safely
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS phone VARCHAR(30);
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS department VARCHAR(100);
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE app_users ADD COLUMN IF NOT EXISTS role_id BIGINT;

-- Services catalog
CREATE TABLE IF NOT EXISTS service_offerings (
    id                    BIGSERIAL PRIMARY KEY,
    name                  VARCHAR(100) NOT NULL,
    category              VARCHAR(60)  NOT NULL DEFAULT 'General',
    description           VARCHAR(500),
    duration_minutes      INTEGER      NOT NULL DEFAULT 15,
    max_capacity_per_slot INTEGER      NOT NULL DEFAULT 1,
    fee_amount            NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    active                BOOLEAN      NOT NULL DEFAULT TRUE,
    assigned_staff_id     BIGINT,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_service_offerings_name UNIQUE (name),
    CONSTRAINT fk_service_staff FOREIGN KEY (assigned_staff_id) REFERENCES app_users(id) ON DELETE SET NULL
);

-- Availability windows per service
CREATE TABLE IF NOT EXISTS availabilities (
    id                    BIGSERIAL PRIMARY KEY,
    service_id            BIGINT      NOT NULL,
    day_of_week           VARCHAR(12) NOT NULL,
    start_time            TIME        NOT NULL,
    end_time              TIME        NOT NULL,
    slot_duration_minutes INTEGER     NOT NULL DEFAULT 30,
    max_bookings_per_slot INTEGER     NOT NULL DEFAULT 1,
    active                BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_availability_service FOREIGN KEY (service_id) REFERENCES service_offerings(id) ON DELETE CASCADE,
    CONSTRAINT uk_availability_service_day UNIQUE (service_id, day_of_week, start_time, end_time)
);

-- Extend appointments safely
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS appointments_status_check;
ALTER TABLE appointments ADD CONSTRAINT appointments_status_check
    CHECK (status IN ('WAITING', 'SERVING', 'COMPLETED', 'SKIPPED', 'CANCELLED'));
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS phone VARCHAR(30);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS appointment_time TIME;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS notes VARCHAR(500);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS reference_code VARCHAR(32);
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS user_id BIGINT;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS service_id BIGINT;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS staff_id BIGINT;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS started_at TIMESTAMP;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS completed_at TIMESTAMP;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP;
ALTER TABLE appointments ADD COLUMN IF NOT EXISTS cancellation_reason VARCHAR(300);

-- Foreign keys on appointments (idempotent via separate checks not needed on fresh column; PostgreSQL adds cleanly)
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS fk_appointments_user;
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_user FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE SET NULL;
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS fk_appointments_service;
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_service FOREIGN KEY (service_id) REFERENCES service_offerings(id) ON DELETE SET NULL;
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS fk_appointments_staff;
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_staff FOREIGN KEY (staff_id) REFERENCES app_users(id) ON DELETE SET NULL;

-- Backfill reference codes for any existing MVP appointments
UPDATE appointments SET reference_code = 'QF-' || LPAD(CAST(id AS VARCHAR), 6, '0') WHERE reference_code IS NULL;

-- Unique constraint on reference_code
CREATE UNIQUE INDEX IF NOT EXISTS uk_appointments_reference_code ON appointments(reference_code);

-- Concurrency-safe daily queue counter table (locked with SELECT ... FOR UPDATE)
CREATE TABLE IF NOT EXISTS queue_counters (
    id               BIGSERIAL PRIMARY KEY,
    appointment_date DATE        NOT NULL,
    service_key      VARCHAR(100) NOT NULL,
    last_number      INTEGER     NOT NULL DEFAULT 0,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_queue_counter_date_service UNIQUE (appointment_date, service_key)
);

-- Real-time queue entries linked 1-to-1 with appointments
CREATE TABLE IF NOT EXISTS queue_entries (
    id                     BIGSERIAL PRIMARY KEY,
    appointment_id         BIGINT      NOT NULL,
    service_id             BIGINT,
    service_name           VARCHAR(100) NOT NULL,
    queue_date             DATE        NOT NULL,
    queue_number           INTEGER     NOT NULL,
    queue_position         INTEGER     NOT NULL DEFAULT 0,
    status                 VARCHAR(20) NOT NULL DEFAULT 'WAITING',
    estimated_wait_minutes INTEGER     NOT NULL DEFAULT 0,
    notified_approaching   BOOLEAN     NOT NULL DEFAULT FALSE,
    called_at              TIMESTAMPTZ,
    started_at             TIMESTAMPTZ,
    completed_at           TIMESTAMPTZ,
    skipped_at             TIMESTAMPTZ,
    version                BIGINT      NOT NULL DEFAULT 0,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_queue_entries_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_queue_entry_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE,
    CONSTRAINT fk_queue_entry_service FOREIGN KEY (service_id) REFERENCES service_offerings(id) ON DELETE SET NULL
);

-- Notifications table
CREATE TABLE IF NOT EXISTS notifications (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT,
    recipient_email VARCHAR(160) NOT NULL,
    appointment_id  BIGINT,
    type            VARCHAR(40)  NOT NULL,
    title           VARCHAR(160) NOT NULL,
    message         VARCHAR(600) NOT NULL,
    channel         VARCHAR(20)  NOT NULL DEFAULT 'IN_APP',
    sent            BOOLEAN      NOT NULL DEFAULT FALSE,
    read_status     BOOLEAN      NOT NULL DEFAULT FALSE,
    delivery_status VARCHAR(40)  NOT NULL DEFAULT 'CREATED',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at         TIMESTAMPTZ,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE SET NULL,
    CONSTRAINT fk_notifications_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL
);

-- Foreign key on app_users.role_id
ALTER TABLE app_users DROP CONSTRAINT IF EXISTS fk_app_users_role;
ALTER TABLE app_users ADD CONSTRAINT fk_app_users_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE SET NULL;

-- Performance indexes
CREATE INDEX IF NOT EXISTS idx_app_users_role ON app_users(role);
CREATE INDEX IF NOT EXISTS idx_app_users_active ON app_users(active);

CREATE INDEX IF NOT EXISTS idx_appointments_date ON appointments(appointment_date);
CREATE INDEX IF NOT EXISTS idx_appointments_date_status ON appointments(appointment_date, status);
CREATE INDEX IF NOT EXISTS idx_appointments_user_date ON appointments(user_id, appointment_date);
CREATE INDEX IF NOT EXISTS idx_appointments_staff_date ON appointments(staff_id, appointment_date);
CREATE INDEX IF NOT EXISTS idx_appointments_service_date_time ON appointments(service_id, appointment_date, appointment_time);
CREATE INDEX IF NOT EXISTS idx_appointments_email ON appointments(email);

CREATE INDEX IF NOT EXISTS idx_queue_entries_date_status ON queue_entries(queue_date, status);
CREATE INDEX IF NOT EXISTS idx_queue_entries_service_date ON queue_entries(service_id, queue_date, queue_number);
CREATE INDEX IF NOT EXISTS idx_queue_entries_date_number ON queue_entries(queue_date, queue_number);

CREATE INDEX IF NOT EXISTS idx_notifications_user_read ON notifications(user_id, read_status);
CREATE INDEX IF NOT EXISTS idx_notifications_appointment ON notifications(appointment_id);
CREATE INDEX IF NOT EXISTS idx_notifications_created_at ON notifications(created_at);

CREATE INDEX IF NOT EXISTS idx_services_active ON service_offerings(active);
CREATE INDEX IF NOT EXISTS idx_availabilities_service_day ON availabilities(service_id, day_of_week);
