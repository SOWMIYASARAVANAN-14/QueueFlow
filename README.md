# 🚀 QueueFlow – Real-Time Appointment & Queue Management Platform

A full-stack appointment and queue management platform built using **Java, Spring Boot, React, PostgreSQL, and Redis**, designed to simplify service bookings and manage queues with real-time updates.

---

## 🧠 Project Overview

QueueFlow provides a centralized platform where customers can book appointments, track their queue position, and receive status updates, while staff and administrators manage services, appointments, and daily operations.

The platform follows a role-based architecture with three user roles:

- **Admin** – Manages users, staff, services, appointments, and analytics.
- **Staff** – Manages appointments and handles live queue operations.
- **Customer** – Browses services, books appointments, and tracks queue status.

QueueFlow is designed as a configurable service-based platform that can support appointment workflows across different service environments.

---

## ⚙️ Technical Highlights

- ☕ **Java 21 & Spring Boot** for backend application development.
- 🔐 **Spring Security and JWT** for authentication and role-based access control.
- ⚛️ **React and Vite** for the frontend application.
- 🐘 **PostgreSQL** for persistent data storage.
- ⚡ **Redis** for caching and supporting real-time application workflows.
- 🔄 **WebSockets (STOMP)** for live queue status updates.
- 🐳 **Docker and Docker Compose** for containerization.
- ☁️ **Terraform** for AWS infrastructure configuration.
- 🔁 **GitHub Actions** for automated build and test workflows.

---

## 🗂️ Core Features

### 🔐 Authentication & Authorization
- JWT-based authentication.
- BCrypt password hashing.
- Role-based access control for Admin, Staff, and Customer.
- Secure customer registration.
- Token invalidation during logout.

### 📅 Appointment Management
- Browse available services.
- View available appointment slots.
- Book appointments.
- Reschedule and cancel appointments.
- Prevent duplicate bookings and overbooking.

### 🔄 Real-Time Queue Management
- Automatic queue entry creation.
- Live queue status updates.
- Queue lifecycle management:
  - WAITING
  - SERVING
  - COMPLETED
  - SKIPPED
  - CANCELLED
- Real-time synchronization using WebSockets.

### 📊 Dashboards & Analytics
- Admin dashboard with operational statistics.
- Staff dashboard for appointment and queue management.
- Customer dashboard with appointment history.
- Appointment search and filtering.

### 🔔 Notifications
- Appointment and queue-related notifications.
- Configurable email integration with fallback handling.

---

## 📡 Architecture Approach

QueueFlow follows a layered backend architecture with a React frontend and event-driven communication for live queue updates.

- Frontend requests are routed through Nginx.
- Spring Boot handles business logic, authentication, and APIs.
- PostgreSQL stores application data.
- Redis supports caching and token-related operations.
- WebSockets broadcast queue updates to connected clients.
- Docker Compose coordinates the application services.

### Architecture Diagram

```mermaid
flowchart TD
    A[Customer / Staff / Admin] --> B[React Frontend]
    B --> C[Nginx Reverse Proxy]
    C --> D[Spring Boot REST APIs]
    D --> E[(PostgreSQL)]
    D --> F[(Redis)]
    D --> G[WebSocket / STOMP]
    G --> B
```

### Appointment Workflow

```mermaid
flowchart TD
    A[Customer Login] --> B[Browse Services]
    B --> C[Select Appointment Slot]
    C --> D[Book Appointment]
    D --> E{Slot Available?}
    E -->|Yes| F[Appointment Confirmed]
    E -->|No| G[Booking Rejected]
    F --> H[Queue Entry Created]
    H --> I[Staff Updates Queue]
    I --> J[Real-Time Customer Update]
    J --> K[Appointment Completed]
```

---

## 🛠️ Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, Vite, JavaScript |
| Backend | Java 21, Spring Boot |
| Security | Spring Security, JWT, BCrypt |
| Database | PostgreSQL 16 |
| Cache | Redis 7 |
| Real-Time Communication | WebSockets, STOMP |
| API Documentation | Swagger / OpenAPI |
| Containerization | Docker, Docker Compose |
| Web Server | Nginx |
| Infrastructure as Code | Terraform |
| CI/CD | GitHub Actions |
| Cloud Configuration | AWS |

---


## 📸 Screenshots

![QueueFlow Application](screenshots/output.png)

## 🎯 Use Cases

QueueFlow can be configured for service-based appointment workflows such as:

- 🏥 Hospital appointment scheduling.
- 🏦 Bank customer service queues.
- 🎓 College administrative services.
- 💇 Salon appointment booking.
- 🏢 Government service centres.
- 🛎️ Customer support and service desks.

The services and workflows can be configured based on the organization's requirements.

---

## 📌 Future Enhancements

- Multi-tenant organization support.
- SMS and WhatsApp notifications.
- QR-based customer check-in.
- Multi-branch service management.
- Advanced reporting and analytics.
- Enhanced cloud deployment automation.

---

## 👩‍💻 Project Information

**Project:** QueueFlow  
**Category:** Full-Stack Development | Backend Engineering | Cloud & DevOps  
**Repository:** https://github.com/SOWMIYASARAVANAN-14/QueueFlow

Built to explore secure backend development, real-time communication, concurrency handling, database management, containerization, and cloud infrastructure automation.