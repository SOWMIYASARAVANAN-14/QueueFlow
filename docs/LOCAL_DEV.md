# Local Development Guide

## Option 1: Full Stack via Docker Compose (Recommended)

```bash
cp .env.example .env
# Edit .env with strong local values
docker compose up --build -d
docker compose ps
```

- Web UI: <http://localhost:8081>
- API: <http://localhost:8080/api/health>
- Swagger UI: <http://localhost:8080/swagger-ui.html>

### Initial Admin Provisioning
Public registration always creates `CUSTOMER` accounts. To bootstrap your first `ADMIN` safely:
```env
ADMIN_BOOTSTRAP_ENABLED=true
ADMIN_BOOTSTRAP_NAME=QueueFlow Admin
ADMIN_BOOTSTRAP_EMAIL=admin@example.com
ADMIN_BOOTSTRAP_PASSWORD=replace_with_a_strong_admin_password
```
Restart backend once, sign in, and set `ADMIN_BOOTSTRAP_ENABLED=false` afterward.

### Enabling Optional Email Notifications (SMTP)
```env
MAIL_ENABLED=true
MAIL_FROM=no-reply@yourdomain.com
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your-smtp-user
SMTP_PASSWORD=your-app-password
```

## Option 2: Run Services Individually

### Backend (Java 21 + Maven)
```bash
cd backend
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/queueflow_db
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=your_password
export REDIS_ENABLED=false   # optional if Redis is not running locally
mvn spring-boot:run
```

### Frontend (Node 22 + Vite)
```bash
cd frontend
npm install
npm run dev
```
Open <http://localhost:5173> (Vite proxies `/api` and `/ws` to `http://localhost:8080`).

## Running Tests
```bash
cd backend && mvn test
cd frontend && npm test
```
