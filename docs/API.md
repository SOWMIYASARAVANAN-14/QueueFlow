# QueueFlow REST & WebSocket API Reference

Base URL: `http://localhost:8080/api`  
Interactive OpenAPI / Swagger UI: `http://localhost:8080/swagger-ui.html`  
Authentication header for protected routes: `Authorization: Bearer <jwt_token>`

## 1. Authentication (`/api/auth`)

### Register Customer
`POST /api/auth/register` *(Public — always assigns `CUSTOMER` role)*
```json
{
  "fullName": "Priya Kumar",
  "email": "priya@example.com",
  "password": "StrongPassword123",
  "phone": "+91 98765 43210"
}
```
Response `201 Created`:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "userId": 1,
  "fullName": "Priya Kumar",
  "email": "priya@example.com",
  "role": "CUSTOMER"
}
```

### Login
`POST /api/auth/login` *(Public)*
```json
{ "email": "priya@example.com", "password": "StrongPassword123" }
```

### Logout
`POST /api/auth/logout` *(Authenticated — blacklists JWT in Redis until expiry)*

### Current Profile / Update / Change Password
- `GET /api/auth/me`
- `PUT /api/auth/me` — `{ "fullName": "...", "phone": "...", "department": "..." }`
- `POST /api/auth/change-password` — `{ "currentPassword": "...", "newPassword": "..." }`

## 2. Services & Availability (`/api/services`)

- `GET /api/services?includeInactive=false` *(Public)*
- `GET /api/services/{id}` *(Public)*
- `GET /api/services/{id}/slots?date=YYYY-MM-DD` *(Public)*
- `POST /api/services` *(ADMIN)*
- `PUT /api/services/{id}` *(ADMIN, STAFF)*
- `PATCH /api/services/{id}/active` *(ADMIN)* — `{ "active": false }`
- `DELETE /api/services/{id}` *(ADMIN — soft deactivation)*
- `GET /api/services/{id}/availability` *(ADMIN, STAFF)*
- `POST /api/services/{id}/availability` *(ADMIN, STAFF)*
- `DELETE /api/availability/{availabilityId}` *(ADMIN)*

## 3. Appointments (`/api/appointments`)

### Book Appointment
`POST /api/appointments` *(Authenticated)*
```json
{
  "serviceId": 1,
  "appointmentDate": "2027-01-15",
  "appointmentTime": "10:00:00",
  "phone": "+91 98765 43210",
  "notes": "First visit"
}
```
Response `201 Created`:
```json
{
  "id": 12,
  "referenceCode": "QF-20270115-0012",
  "customerName": "Priya Kumar",
  "email": "priya@example.com",
  "serviceId": 1,
  "serviceName": "General Consultation",
  "appointmentDate": "2027-01-15",
  "appointmentTime": "10:00:00",
  "status": "WAITING",
  "queueNumber": 3,
  "queuePosition": 2,
  "estimatedWaitMinutes": 20
}
```
Duplicate booking or full slot returns `409 Conflict`. Past dates return `400 Bad Request`.

### Other Endpoints
- `GET /api/appointments?date=YYYY-MM-DD`
- `GET /api/appointments/mine?status=&page=0&size=20`
- `GET /api/appointments/search?date=&status=&serviceId=&staffId=&search=&page=0&size=20`
- `GET /api/appointments/{id}`
- `PUT /api/appointments/{id}/reschedule`
- `POST /api/appointments/{id}/cancel`
- `PATCH /api/appointments/{id}/status`

## 4. Real-Time Queue (`/api/queue` & WebSocket `/ws`)

- `GET /api/queue/board?date=YYYY-MM-DD&serviceId=` *(Public)*
- `GET /api/queue/appointments/{appointmentId}` *(Authenticated)*
- `POST /api/queue/appointments/{appointmentId}/start` *(STAFF, ADMIN)*
- `POST /api/queue/appointments/{appointmentId}/complete` *(STAFF, ADMIN)*
- `POST /api/queue/appointments/{appointmentId}/skip` *(STAFF, ADMIN)*
- `POST /api/queue/appointments/{appointmentId}/recall` *(STAFF, ADMIN)*
- `POST /api/queue/appointments/{appointmentId}/cancel` *(STAFF, ADMIN)*

### WebSocket / STOMP Subscriptions
Connect to `ws://localhost:8080/ws` (or `wss://<domain>/ws` behind Nginx):
- `/topic/queue/{YYYY-MM-DD}` — live board snapshot updates for all services
- `/topic/queue/{serviceId}/{YYYY-MM-DD}` — service-specific live queue updates
- `/topic/user/{userId}/notifications` — real-time personal alerts

## 5. Dashboard & Analytics

- `GET /api/dashboard?date=YYYY-MM-DD`
- `GET /api/analytics/report?date=YYYY-MM-DD` *(ADMIN, STAFF)*

## 6. Users & Staff Management

- `GET /api/users?role=&active=&search=&page=0&size=20` *(ADMIN)*
- `POST /api/users` *(ADMIN)*
- `PATCH /api/users/{id}/role` *(ADMIN)*
- `PATCH /api/users/{id}/status` *(ADMIN)*
- `GET /api/staff` *(ADMIN, STAFF)*
- `GET /api/customers` *(ADMIN, STAFF)*

## 7. Notifications (`/api/notifications`)

- `GET /api/notifications?page=0&size=20`
- `GET /api/notifications/unread-count`
- `PATCH /api/notifications/{id}/read`
- `POST /api/notifications/read-all`

## Standard Error Format

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "You already have an appointment booked for this service and time slot.",
  "path": "/api/appointments",
  "timestamp": "2026-12-25T05:30:00Z",
  "fieldErrors": {}
}
```
