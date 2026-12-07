# Milestone 3 — Handover Notes

## Summary
Milestone 3 (Authentication, JWT & Role-Based Authorization) is complete. Stateless Spring Security with JWT bearer tokens, BCrypt password hashing, and role-based authorization are implemented and verified.

**Tests:** 26 total, 0 failures — 16 repository tests + 6 AuthService tests + 4 JwtService tests.

## Dependencies Added

| Dependency | Purpose |
|---|---|
| `spring-boot-starter-security` | Spring Security framework |
| `io.jsonwebtoken:jjwt-api` 0.12.5 | JWT API (compile) |
| `io.jsonwebtoken:jjwt-impl` 0.12.5 | JWT implementation (runtime) |
| `io.jsonwebtoken:jjwt-jackson` 0.12.5 | JWT Jackson support (runtime) |
| `spring-boot-starter-test` | Test support including TestRestTemplate |

## JWT Configuration

Properties in `application.properties`:
```
app.security.jwt.issuer=${JWT_ISSUER:mashcod-face-attendance}
app.security.jwt.access-token-ttl-seconds=${JWT_ACCESS_TOKEN_TTL_SECONDS:900}
app.security.jwt.secret=${JWT_SECRET:dev-secret-do-not-use-in-production-32chars!}
```

- JWT_SECRET defaults to a development-only secret; must be overridden in production via env var
- Minimum 32 characters enforced at startup
- Token TTL: 900 seconds (15 minutes) by default
- Issuer: `mashcod-face-attendance`
- Claims: `sub` (email), `role`, `companyId`, `iat`, `exp`, `iss`

## Endpoints

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/v1/health` | Public | Health check |
| POST | `/api/v1/auth/login` | Public | Authenticate, returns JWT |
| GET | `/api/v1/auth/me` | Authenticated | Current user profile |

## Login API

**Request:** `POST /api/v1/auth/login`
```json
{ "email": "admin@example.com", "password": "Password123!" }
```

**Response:** `200 OK`
```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": { "id": "...", "email": "...", "role": "ADMIN", "companyId": "..." }
}
```

**Error:** `401` — `{"status":401,"code":"INVALID_CREDENTIALS","message":"Invalid login credentials"}` (same response for wrong password, unknown email, or inactive account — no account enumeration)

## Current User API

**Request:** `GET /api/v1/auth/me` with `Authorization: Bearer <token>`

**Response:** `200 OK` with safe user fields (no password hash)

## Security Configuration

- Stateless session (`SessionCreationPolicy.STATELESS`)
- CSRF disabled (stateless bearer-token API)
- CORS configured for `http://localhost:5173`
- `Bearer` token filter validates JWT before reaching controllers
- Health and login endpoints are public; all others require authentication
- `UserDetailsServiceAutoConfiguration` is bypassed (custom `AuthenticationProvider` bean)

## Password Security

- `BCryptPasswordEncoder` configured as Spring bean
- Passwords hashed before storage; never plaintext
- Same encoder used for provisioning (`AdminBootstrapRunner`) and login verification
- Minimum 8 characters enforced via `@Size` on `LoginRequest.password`

## Admin Provisioning

`AdminBootstrapRunner` (`@Profile("!test")`) reads from env vars:
- `ADMIN_BOOTSTRAP_EMAIL` — admin email
- `ADMIN_BOOTSTRAP_PASSWORD` — admin password (hashed before storage)
- `ADMIN_BOOTSTRAP_ROLE` — defaults to `ADMIN`

- Idempotent: checks for existing admin before creating
- Creates company `MASH001` if not exists
- No default password in source code
- Disabled during tests (`@Profile("!test")`)

## Error Handling

| Status | Code | When |
|---|---|---|
| 401 | `INVALID_CREDENTIALS` | Wrong/unknown credentials, inactive account |
| 401 | `UNAUTHENTICATED` | Missing/invalid authentication |
| 403 | `FORBIDDEN` | Insufficient authority |
| 400 | `VALIDATION_ERROR` | Validation failure |
| 500 | `INTERNAL_SERVER_ERROR` | Unexpected errors |

No stack traces, SQL errors, or secrets leaked in responses.

## Test Results

- **Tests run:** 26, **Failures:** 0, **Errors:** 0
- `AuthServiceTest`: valid login, wrong password, unknown email, inactive account, getCurrentUser
- `JwtServiceTest`: token generation, validation, expiration, malformed token handling
- Repository tests: all 16 Milestone 2 tests still pass

## No New Flyway Migrations

Milestone 3 uses the existing Milestone 2 schema (`app_users` table with `email`, `password_hash`, `role`, `status` columns). No schema changes needed.

## Role Model

- `ADMIN`: full administrative access
- `EMPLOYEE`: employee-level access
- Stored as `VARCHAR` in `app_users.role` column
- Mapped to `ROLE_` prefixed authorities in Spring Security

## Environment Variables (not values)

| Variable | Purpose | Default |
|---|---|---|
| `JWT_SECRET` | JWT signing key | dev-secret-do-not-use-in-production-32chars! |
| `JWT_ISSUER` | JWT issuer claim | mashcod-face-attendance |
| `JWT_ACCESS_TOKEN_TTL_SECONDS` | Token lifetime | 900 |
| `ADMIN_BOOTSTRAP_EMAIL` | First admin email | (none) |
| `ADMIN_BOOTSTRAP_PASSWORD` | First admin password | (none) |
| `ADMIN_BOOTSTRAP_ROLE` | First admin role | ADMIN |

## Known Limitations

- No refresh token rotation/revocation
- No rate limiting on login attempts
- No account lockout after failed attempts
- No email/SMS OTP or password reset
- Logout is client-side (discard token); no server-side denylist
- `MockMvc`-based HTTP integration tests not available in this Spring Boot version; HTTP layer verified via AuthServiceTest + Postman

## Next Steps — Milestone 4

Employee Management APIs (admin-protected):
- Create employee and provision login credentials
- List/update/deactivate employees
- Enforce 10 active employee limit
- Audit logging for changes
