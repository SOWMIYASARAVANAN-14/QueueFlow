-- QueueFlow V3 Seed Reference Data
-- Seeds roles, initial realistic service offerings, and weekday availability windows.
-- Does NOT create hardcoded admin passwords.

INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'System administrator with full access to users, staff, services, queues, and analytics'),
    ('STAFF', 'Service staff who manage assigned appointments and live customer queues'),
    ('CUSTOMER', 'End user who books appointments, tracks live queues, and manages bookings')
ON CONFLICT (name) DO NOTHING;

-- Backfill role_id for any existing users
UPDATE app_users u
SET role_id = r.id
FROM roles r
WHERE u.role = r.name AND u.role_id IS NULL;

-- Initial service catalog (covering healthcare, banking, education, government, customer service)
INSERT INTO service_offerings (name, category, description, duration_minutes, max_capacity_per_slot, fee_amount, active) VALUES
    ('General Consultation', 'Healthcare', 'Standard outpatient consultation and health assessment with a duty physician.', 20, 2, 0.00, TRUE),
    ('Document Verification', 'Government', 'Identity, address, and certificate verification desk for official filings.', 15, 3, 0.00, TRUE),
    ('Customer Support', 'Service Centre', 'Dedicated resolution desk for account inquiries, escalations, and billing help.', 15, 2, 0.00, TRUE),
    ('Payment Assistance', 'Banking', 'Cashier, wire transfer, fee settlement, and transaction reconciliation desk.', 10, 3, 0.00, TRUE),
    ('Account Opening & KYC', 'Banking', 'New account onboarding, KYC checks, and card activation services.', 30, 1, 0.00, TRUE),
    ('Academic Advising', 'Education', 'Course registration guidance, transcript requests, and student counselling.', 20, 2, 0.00, TRUE)
ON CONFLICT (name) DO NOTHING;

-- Default Mon-Sat availability (09:00 - 17:00) for seeded services
INSERT INTO availabilities (service_id, day_of_week, start_time, end_time, slot_duration_minutes, max_bookings_per_slot, active)
SELECT s.id, d.day_of_week, TIME '09:00:00', TIME '17:00:00', 30, s.max_capacity_per_slot, TRUE
FROM service_offerings s
CROSS JOIN (VALUES
    ('MONDAY'), ('TUESDAY'), ('WEDNESDAY'), ('THURSDAY'), ('FRIDAY'), ('SATURDAY')
) AS d(day_of_week)
ON CONFLICT (service_id, day_of_week, start_time, end_time) DO NOTHING;

-- Backfill queue_entries for any existing MVP appointments that predate V2
INSERT INTO queue_entries (appointment_id, service_id, service_name, queue_date, queue_number, queue_position, status, estimated_wait_minutes)
SELECT a.id, s.id, a.service_name, a.appointment_date, a.queue_number, 0, a.status, 0
FROM appointments a
LEFT JOIN service_offerings s ON LOWER(s.name) = LOWER(a.service_name)
WHERE NOT EXISTS (
    SELECT 1 FROM queue_entries qe WHERE qe.appointment_id = a.id
);

-- Seed queue_counters to stay ahead of any existing MVP appointments
INSERT INTO queue_counters (appointment_date, service_key, last_number)
SELECT appointment_date, 'GLOBAL', MAX(queue_number)
FROM appointments
GROUP BY appointment_date
ON CONFLICT (appointment_date, service_key)
DO UPDATE SET last_number = GREATEST(queue_counters.last_number, EXCLUDED.last_number);
