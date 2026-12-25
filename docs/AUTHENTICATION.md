# QueueFlow Authentication

## Features
- Customer registration and login endpoints.
- BCrypt password hashing (raw passwords are never stored).
- Signed JWT bearer tokens with a 120-minute default lifetime.
- Roles: `CUSTOMER`, `STAFF`, `ADMIN` (public registration creates `CUSTOMER` only).
- `/api/auth/me` returns the authenticated user's profile.
- All endpoints except health and register/login require a valid bearer token.
- React login/register screen stores the token in browser localStorage and sends it on API requests.

## API endpoints

### Register
`POST /api/auth/register`

```json
{"fullName":"Sowmiya","email":"sowmiya@example.com","password":"StrongPass123"}
```

### Login
`POST /api/auth/login`

```json
{"email":"sowmiya@example.com","password":"StrongPass123"}
```

Both return `token`, `tokenType`, `userId`, `fullName`, `email`, and `role`.

### Current user
`GET /api/auth/me`
Header: `Authorization: Bearer <token>`

## Local configuration
Set `JWT_SECRET` in `.env` to a random secret with at least 32 characters. Do not commit `.env`. The example fallback is for local development only and must be replaced before deployment.

## Roles
New self-registered users receive `CUSTOMER`. `STAFF` and `ADMIN` are defined for subsequent staff-management/admin provisioning. Do not change the role from a client request. Create privileged users only through a trusted administrative process.

## Existing database volume
Changing `POSTGRES_DB` / `POSTGRES_USER` in `.env` does not reinitialize an existing PostgreSQL data volume. Preserve the volume if it contains appointments. If the database is already running with the values in the current volume, keep those credentials consistent. `docker compose down -v` permanently deletes the local database volume and should only be used when you intentionally want to erase all local data.
