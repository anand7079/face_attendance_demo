# MASHCOD Face Attendance
## Milestone 3 – Authentication, JWT & Role-Based Authorization

**Prerequisites:** Milestones 1 and 2 are complete and verified.  
**Stack:** Java 21, Spring Boot 3.x, Spring Security 6.x, Spring Data JPA, PostgreSQL (Neon), Flyway, Maven.  
**UI:** Not included. Test through Postman.

---

## 1. Goal

Implement secure authentication and authorization for the demo application.

At completion:
- An administrator can authenticate using a provisioned account.
- An employee can authenticate if their account is enabled and credentials exist.
- Passwords are stored only as secure one-way hashes.
- The backend issues and validates signed JWT access tokens.
- Protected endpoints reject missing, invalid, expired and tampered tokens.
- Role-based authorization separates ADMIN and EMPLOYEE access.
- Authentication responses do not expose password hashes, face data or secrets.
- Security tests and Postman tests pass locally and on Render.

This milestone does not implement employee CRUD, attendance, face recognition, GPS checks, UI, password reset, or refresh-token rotation.

---

## 2. Decisions to confirm before coding

Inspect the actual Milestone 2 `UserAccount` entity, repositories and database schema first. Confirm:

1. Login identifier: email, username, employee code, or another field.
2. Whether that identifier is unique globally or within a company.
3. Whether every employee has a login account.
4. Whether admin and employee accounts use the same entity.
5. How accounts link to companies and employees.
6. Which columns represent active, disabled or locked status.
7. Whether role is an enum/column or a role/authority relationship.

Use the existing schema. If a required field or constraint is missing, add a new Flyway migration; never edit a migration already applied to Neon.

For the first demo, the expected roles are:
- `ADMIN`: manage company configuration and employees; later access attendance reports.
- `EMPLOYEE`: later access their own profile and attendance operations.

Use the role model already established in the schema. Do not create a second, conflicting source of role information.

### Token strategy

For the initial version:
- Use signed JWT access tokens.
- Use a configurable short lifetime, for example 15 minutes.
- Do not add refresh tokens in this milestone unless already explicitly required.
- Keep signing secrets/keys in environment variables, never source control.
- Use a strong random secret or an asymmetric key pair, based on the selected JWT implementation.
- Never log complete JWTs.

JWTs are bearer credentials. Anyone who obtains one can use it until expiry, so protect them accordingly.

---

## 3. Scope

### Included
1. Spring Security dependency and configuration.
2. Password hashing and verification.
3. UserDetailsService or equivalent account-loading service.
4. Authentication service.
5. JWT creation, parsing, signature and expiry validation.
6. Bearer-token authentication integration.
7. Public/protected endpoint rules.
8. Role-based authorization.
9. Safe authentication DTOs and error responses.
10. Safe first-admin provisioning.
11. Unit, integration and security tests.
12. Postman authentication and authorization tests.

### Excluded
- Employee create/update/deactivate APIs.
- Face enrollment or verification.
- GPS/geofence validation.
- Check-in/check-out.
- Reports and CSV export.
- Email/SMS OTP or password reset.
- Refresh-token rotation/revocation infrastructure.
- Multi-factor authentication.
- Multi-company onboarding and billing.

---

## 4. Suggested package structure

Adapt to the existing root package and naming conventions. Do not duplicate Milestone 2 entities or repositories.

```text
src/main/java/<base-package>/
├── security/
│   ├── config/
│   │   └── SecurityConfig.java
│   ├── jwt/
│   │   ├── JwtService.java
│   │   └── JwtAuthenticationFilter.java  # if using a custom filter
│   ├── user/
│   │   └── CustomUserDetailsService.java
│   └── principal/
│       └── AuthenticatedUser.java        # only if useful
├── auth/
│   ├── controller/
│   │   └── AuthController.java
│   ├── dto/
│   │   ├── LoginRequest.java
│   │   ├── LoginResponse.java
│   │   └── AuthUserResponse.java
│   └── service/
│       └── AuthService.java
└── ...
```

---

## 5. Dependencies

Inspect `pom.xml` and add only missing dependencies compatible with the existing Spring Boot version.

Expected categories:
- `spring-boot-starter-security`
- A supported JWT implementation, or Spring Security OAuth2 Resource Server/Jose support.
- `spring-boot-starter-validation`, if not already present.
- `spring-security-test` for tests.
- Existing JPA, PostgreSQL and Flyway dependencies remain unchanged.

Choose one JWT approach and use it consistently. Spring Security's Resource Server/Jose support is a good integrated option. Alternatively, use a maintained JWT library such as JJWT after verifying compatible versions and current APIs. Do not mix libraries or copy outdated examples. Record the chosen library and version.

---

## 6. Password security

Use Spring Security's `PasswordEncoder` abstraction with BCrypt or Argon2.

Example using BCrypt:

```java
@Bean
PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

Requirements:
- Hash passwords before saving.
- Never store plaintext passwords or reversibly encrypt them.
- Never log passwords or password hashes.
- Never return hashes in API responses.
- Use the same configured encoder for provisioning and login verification.
- Define a reasonable minimum length and reject blank passwords.
- Do not silently trim or alter passwords.

Rate limiting and monitoring repeated login failures are important before public production use. If account lockout fields do not exist, document that lockout/rate limiting is not yet implemented rather than inventing a partial mechanism.

---

## 7. First administrator provisioning

Do not create a public `/register-admin` endpoint.

Provision the first admin through a controlled one-time mechanism, such as:
- a temporary, explicitly enabled bootstrap runner that reads credentials from environment variables, checks whether an admin already exists, hashes the password and exits; or
- a one-off secured database/bootstrap procedure designed for the actual schema.

It must:
- Be idempotent and not create duplicate admins on restart.
- Have no default password in source code.
- Never print credentials or hashes.
- Be disabled after initial provisioning, or remain safely idempotent and explicitly gated.
- Never commit real passwords in `.env`, SQL migrations or configuration files.

Do not seed real employee credentials in migration SQL.

---

## 8. Authentication API contract

Use a versioned route consistent with Milestone 1, for example:

`POST /api/v1/auth/login`

Example request only; adapt the login field to the actual account model:

```json
{
  "loginId": "admin@example.com",
  "password": "provided-through-Postman"
}
```

Use `@Valid`. Never log the request password or include it in validation errors.

Example successful response shape:

```json
{
  "accessToken": "<signed-jwt>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": "account-id",
    "loginId": "admin@example.com",
    "role": "ADMIN"
  }
}
```

`expiresIn` must reflect the configured lifetime. Return only safe, necessary account fields.

For an unknown login ID and an incorrect password, return the same public failure response, for example:

```json
{
  "status": 401,
  "code": "INVALID_CREDENTIALS",
  "message": "Invalid login credentials"
}
```

Do not reveal whether the account exists or is disabled.

Also implement:

`GET /api/v1/auth/me`

Return the authenticated account's safe profile and role. Do not return password hashes or sensitive columns.

For stateless JWTs, logout on the client means discarding the token. Do not claim that a logout endpoint revokes a copied token unless revocation/denylisting is actually implemented.

---

## 9. JWT design and validation

Suggested minimal claims:
- `sub`: stable account/user identifier.
- `iss`: configured issuer.
- `iat`: issued-at timestamp.
- `exp`: expiry timestamp.
- `jti`: unique token ID if useful.
- `roles`/`authorities`: minimum required role information.
- `companyId`: only if required by the authorization design and sourced from trusted server-side account data.

Never put passwords, hashes, face embeddings, GPS coordinates, attendance details, database credentials, API keys or unnecessary personal data in JWTs.

Reject:
- Missing bearer token on protected routes.
- Malformed JWT.
- Invalid signature.
- Expired token.
- Unsupported signing algorithm.
- Incorrect issuer, if configured.
- Missing/invalid required subject or authority claims.

Configure accepted signing algorithms explicitly. Do not trust an algorithm selected solely from an untrusted JWT header.

Illustrative properties; align names with the chosen implementation:

```properties
app.security.jwt.issuer=${JWT_ISSUER}
app.security.jwt.access-token-ttl-seconds=${JWT_ACCESS_TOKEN_TTL_SECONDS:900}
app.security.jwt.secret=${JWT_SECRET}
```

For asymmetric signing, configure private/public keys instead of `JWT_SECRET`. Never commit actual values. Configure them locally and in Render environment settings. Production startup should fail clearly if a required signing secret/key is missing or weak.

---

## 10. Spring Security configuration

Use a stateless API security model.

Requirements:
- Disable server-side HTTP session creation for API authentication.
- Use bearer-token authentication.
- Permit the health endpoint required by hosting.
- Permit the login endpoint.
- Require authentication for `/api/v1/auth/me`.
- Restrict admin routes to ADMIN and employee routes to EMPLOYEE, as appropriate.
- Return JSON `401 Unauthorized` for unauthenticated requests.
- Return JSON `403 Forbidden` for authenticated users lacking permission.
- Configure CORS deliberately when the frontend origin is known. Do not use wildcard origins with credentials.
- Make CSRF handling deliberate for stateless bearer-token APIs. Revisit if cookie-based authentication is introduced.
- Keep authorization rules explicit and ordered.
- Do not expose actuator environment/configuration endpoints publicly.

Authorization intent:

| Endpoint | Access |
|---|---|
| `GET /api/v1/health` | Public/hosting health check |
| `POST /api/v1/auth/login` | Public |
| `GET /api/v1/auth/me` | Authenticated |
| `/api/v1/admin/**` | ADMIN |
| `/api/v1/employee/**` | EMPLOYEE, plus ownership checks in services |

Role checks alone are not enough for employee data. Later services must verify that an employee can access only their own records.

---

## 11. Account loading

Implement `UserDetailsService` or an equivalent account-loading component using the Milestone 2 repository.

It must:
- Normalize the login identifier consistently (for example, lowercase email if email is the login ID).
- Use the exact unique key defined in the database.
- Map the stored role/authority correctly.
- Respect account status fields that actually exist.
- Avoid leaking account existence through public responses.
- Avoid loading face-profile or attendance collections during login.
- Never log credentials or complete token contents.

---

## 12. Error handling

Use consistent responses:
- `401`: missing, invalid or expired authentication.
- `403`: authenticated but insufficient authority.
- `400`: invalid request body or validation failure.
- `429`: only if rate limiting is actually implemented.

Do not return stack traces, SQL errors, signing details, secrets or account-existence clues. Do not turn every exception into 401; distinguish authentication, authorization, validation and unexpected server errors. Reuse the error response format established in Milestone 1.

---

## 13. Automated test plan

Use the test framework and PostgreSQL testing approach established in Milestone 2.

### Password tests
- Raw password matches its generated hash.
- Stored value is not the raw password.
- Wrong password does not match.

### Authentication tests
- Valid enabled account authenticates.
- Wrong password fails.
- Unknown login identifier fails with the same public response.
- Disabled account cannot authenticate.
- Role mapping is correct.
- Password hash is absent from response DTO.

### JWT tests
- Valid token is accepted.
- Expired token is rejected.
- Modified token is rejected.
- Invalid signature is rejected.
- Wrong issuer is rejected when configured.
- Required claims are checked.
- Expiry matches configuration.

### Security integration tests
- Health endpoint works without token.
- Login works without token.
- `/auth/me` without token returns 401.
- `/auth/me` with valid token returns 200.
- Admin-only test route rejects EMPLOYEE with 403.
- Admin-only test route accepts ADMIN.
- Invalid bearer token returns 401.
- CORS behavior matches the configured frontend origin.

Use `spring-security-test` where appropriate. Include real JWT generation/validation in integration tests instead of mocking the security layer in every test.

---

## 14. Postman collection

Create:

`MASHCOD Face Attendance – Milestone 3 Auth`

Suggested environment variables:
- `baseUrl`
- `adminLoginId`
- `adminPassword` (local only; do not export populated)
- `employeeLoginId`
- `employeePassword`
- `adminToken`
- `employeeToken`

Requests:
1. Health check — no token; expect success.
2. Admin login — valid credentials; save access token to `adminToken`.
3. Admin `/auth/me` — bearer `adminToken`; expect 200 and ADMIN.
4. Employee login — valid credentials; save token to `employeeToken`.
5. Employee `/auth/me` — bearer `employeeToken`; expect 200 and EMPLOYEE.
6. `/auth/me` without token — expect 401.
7. `/auth/me` with invalid token — expect 401.
8. Admin-only test route with employee token — expect 403.
9. Admin-only test route with admin token — expect 200.
10. Wrong password — generic 401.
11. Unknown login ID — same generic 401 response.
12. Disabled account — generic authentication failure.

Use a temporary test-only endpoint or method-security integration test for role checks. Do not leave an unnecessary diagnostic endpoint in production. Never include real passwords or JWTs in a shared collection.

---

## 15. Render deployment and secrets

Before deployment:
- Configure a production signing secret/key as a Render environment variable.
- Use different signing material for local/test and production.
- Set issuer and token lifetime.
- Ensure secret values are not committed or printed in logs.
- Keep health endpoint accessible.
- Test login and `/auth/me` over HTTPS.
- Verify tampered tokens are rejected.
- Rotate any secret that was accidentally exposed.
- Never use a default development secret in production.

No new hosting platform or external authentication provider is required for this demo.

---

## 16. Implementation sequence

Complete each step and run its checks before moving on.

### Step 1 — Review existing model
- Inspect Milestone 2 account entity and repository.
- Confirm login identifier, role storage, status fields and relationships.
- Confirm Spring Boot version and API error conventions.

**Exit check:** Authentication design matches the real schema.

### Step 2 — Dependencies and security configuration
- Add missing Spring Security/JWT dependencies.
- Configure stateless security.
- Permit health and login endpoints.
- Verify application starts and a protected test route returns 401.

### Step 3 — Password encoder and account loading
- Configure password encoder.
- Implement account lookup and authority mapping.
- Test password matching and account status.

### Step 4 — Admin provisioning
- Implement safe, idempotent, environment-gated first-admin provisioning.
- Hash password and avoid logging secrets.
- Verify duplicate provisioning does not create duplicate admins.

### Step 5 — Login API
- Implement validated login request and authentication service.
- Return safe response DTO.
- Ensure wrong and unknown credentials have the same public failure.

### Step 6 — JWT
- Implement token signing and validation.
- Validate signature, expiry, issuer and required claims.
- Integrate bearer authentication.
- Test valid, expired, malformed and tampered tokens.

### Step 7 — Current user and authorization
- Implement `/auth/me`.
- Add admin/employee authorization tests or a temporary test-only route.
- Verify 401 versus 403 behavior.

### Step 8 — Automated tests and Postman
- Run unit, integration and security tests.
- Create collection and unpopulated environment template.
- Verify success and failure cases.

### Step 9 — Render deployment
- Configure production signing material and issuer.
- Deploy and test health, login, `/auth/me` and invalid-token behavior.

### Step 10 — Handover
Record role model, login identifier, JWT library/algorithm, issuer, expiry, password encoder, admin provisioning process, environment variable names (not values), test outcomes and known limitations.

---

## 17. Useful commands

From the backend project root:

```bash
mvn clean compile
mvn test
mvn clean package
mvn spring-boot:run
```

On Windows using Maven Wrapper:

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
.\mvnw.cmd clean package
```

---

## 18. Definition of done

- [ ] Account and role model verified against Milestone 2 schema.
- [ ] Spring Security configured as a stateless API.
- [ ] Passwords stored only as secure hashes.
- [ ] No plaintext/default passwords committed.
- [ ] Admin provisioning is controlled and idempotent.
- [ ] Login works for enabled test accounts.
- [ ] Invalid credentials produce a generic failure.
- [ ] JWT signature, expiry and required claims are validated.
- [ ] Missing/invalid/expired token returns 401.
- [ ] Insufficient role returns 403.
- [ ] `/api/v1/auth/me` returns only safe fields.
- [ ] Password hashes, tokens, secrets and biometric data are not logged or returned.
- [ ] Automated tests pass.
- [ ] Postman collection covers success and failure paths.
- [ ] Render deployment works with production secrets.
- [ ] Existing health endpoint remains functional.
- [ ] Handover notes are complete.

---

## 19. Next milestone — Employee Management APIs

After this milestone, implement admin-protected employee operations:
- Create employee and optionally provision login credentials.
- List employees with pagination.
- Get employee by ID.
- Update employee details.
- Activate/deactivate employee.
- Enforce the demo limit of 10 active employees on the server.
- Validate unique employee identifiers within the company.
- Prevent employees from using admin-only operations.
- Add audit logging for important changes.
- Test every endpoint with ADMIN and EMPLOYEE tokens in Postman.

Keep face enrollment and attendance out of Milestone 4 unless the roadmap is explicitly revised.

---

## 20. Implementation handoff and safety

At implementation start, inspect:
- Milestone 2 account entity and repository.
- Role/authority tables or enum.
- Existing Flyway migrations and constraints.
- Application configuration with secrets removed.
- Existing API error response format.
- Current Spring Boot version and dependencies.

Sample class names, JSON fields, role storage and JWT property names in this plan are illustrative. Adapt them to the actual code and schema.

Never share actual passwords, signing keys, bearer tokens, production secrets or real employee biometric data in chat or source control.

**Working rule:** implement one step at a time, run its tests, fix failures, and only then continue.
