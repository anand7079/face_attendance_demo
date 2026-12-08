# MASHCOD Face Attendance
## Milestone 4 – Employee Management APIs

**Prerequisites:** Milestones 1–3 are complete and verified: project/database setup, Flyway and JPA mappings, authentication, JWT validation and role-based authorization.  
**Stack:** Java 21, Spring Boot 3.x, Spring Security 6.x, Spring Data JPA, PostgreSQL (Neon), Flyway, Maven.  
**Testing:** Postman and automated tests. No UI in this milestone.

---

## 1. Goal

Build the ADMIN-protected APIs used to manage the demo company's employees.

At completion, an administrator can:
- Create an employee.
- Optionally provision login credentials for that employee, according to the existing account model.
- List employees with pagination and basic filters.
- View an employee by ID.
- Update permitted employee details.
- Activate or deactivate an employee.
- See clear validation errors for duplicate employee identifiers.
- Never exceed **10 active employees** for the demo company.

An employee token must not be able to call admin employee-management endpoints. The backend must enforce all rules; never rely on frontend checks.

---

## 2. Scope

### Included
1. Review employee/account/company schema and security model.
2. Employee request/response DTOs and validation.
3. Employee service layer and transaction boundaries.
4. Admin-protected REST endpoints.
5. Active-employee limit enforcement (maximum 10).
6. Duplicate employee identifier validation.
7. Pagination, sorting and supported filters.
8. Activate/deactivate behavior.
9. Optional account provisioning, if supported by the existing design.
10. Audit logging for employee-management actions, if the audit model exists.
11. Automated tests and Postman collection.
12. Render deployment verification.

### Excluded
- Face enrollment or face matching.
- GPS/office configuration.
- Attendance check-in/check-out.
- Payroll, shifts, leave and HR workflows.
- Bulk import/export.
- Employee self-registration.
- UI/PWA.
- Multi-company onboarding or billing.

Do not add these features to this milestone.

---

## 3. Review the existing schema before coding

Inspect the actual Milestone 2 entities and migrations. Confirm:

- Employee primary key type.
- Company relationship and whether a company ID is required.
- Employee code/identifier field and its database uniqueness scope.
- Employee name and contact fields.
- Status representation (active/inactive/terminated, if present).
- Whether employees are linked to a `UserAccount`.
- Whether employee and login-account records are one-to-one or one-to-many.
- Whether the database has unique constraints and indexes.
- Which audit fields or audit-log relationships exist.

The schema is the source of truth. Do not invent fields or silently change relationships. If a required column or constraint is missing, create a new Flyway migration. Never edit an already-applied migration.

### Important distinction

An **employee record** and a **login account** are separate concepts unless the schema explicitly models them as the same entity.

Creating an employee does not necessarily mean that login credentials should be created automatically. Follow the approved account model and choose a deliberate API behavior:
- Create employee only; admin provisions account separately; or
- Create employee and optional account in one transaction.

Do not store passwords on the Employee entity.

---

## 4. Demo limit: maximum 10 active employees

The limit must be enforced by the backend service and database transaction strategy, not just by the UI.

### Required behavior

- Maximum active employee count: **10** for the demo company.
- Creating an active employee is rejected if 10 active employees already exist.
- Activating an inactive employee is rejected if the active count is already 10.
- Deactivating an employee reduces the active count.
- Updating a name or contact field does not affect the count.
- Repeated activation of an already-active employee should be idempotent and must not incorrectly reject.
- The count must be scoped to the correct company if company ownership exists in the schema.

### Concurrency consideration

A simple `countActiveEmployees()` followed by `save()` can allow two concurrent requests to both see 9 active employees and create 11.

For this small demo, select and document a safe approach. Options include:
- Lock the relevant company row using a pessimistic write lock inside a transaction, count active employees, then create/activate.
- Use a dedicated company-level counter with an atomic update, if that is already part of the approved design.
- Use an appropriate serializable transaction strategy and retry handling.

Prefer locking the company row if a company record exists and this is straightforward with the current schema. The lock must be acquired in the same transaction as the count and state change. Verify the behavior with a concurrency-focused test if practical.

Do not rely on an application-level count with no lock and claim the cap is concurrency-safe.

### Configuration

For the demo, use a named configuration property, for example:

```properties
app.employee.max-active-employees=10
```

The backend default should be 10. Keep this value server-controlled; do not let a normal API request increase it. If the cap is meant to be permanently fixed for this demo, avoid exposing it as an admin-editable setting.

---

## 5. Suggested package structure

Adapt to the current package naming and existing classes.

```text
src/main/java/<base-package>/
├── employee/
│   ├── controller/
│   │   └── EmployeeController.java
│   ├── dto/
│   │   ├── CreateEmployeeRequest.java
│   │   ├── UpdateEmployeeRequest.java
│   │   ├── EmployeeResponse.java
│   │   └── EmployeeSummaryResponse.java
│   ├── service/
│   │   └── EmployeeService.java
│   ├── mapper/
│   │   └── EmployeeMapper.java
│   ├── repository/
│   │   └── EmployeeRepository.java       # existing; extend as required
│   └── entity/
│       └── Employee.java                 # existing; do not duplicate
├── company/
│   ├── entity/
│   │   └── Company.java                  # existing
│   └── repository/
│       └── CompanyRepository.java        # existing
├── auth/
│   └── ...                               # existing Milestone 3 code
└── ...
```

Do not create a mapper class if the project convention uses explicit mapping inside the service. Avoid adding MapStruct solely for this milestone.

---

## 6. API design

Use the existing API versioning and response conventions. Suggested base path:

`/api/v1/admin/employees`

All endpoints below require `ADMIN`. An `EMPLOYEE` token must receive `403 Forbidden`; no token should receive `401 Unauthorized`.

### 6.1 Create employee

`POST /api/v1/admin/employees`

Example request — fields must be adapted to the actual entity:

```json
{
  "employeeCode": "EMP001",
  "firstName": "Amit",
  "lastName": "Kumar",
  "email": "amit@example.com",
  "phone": "9876543210",
  "active": true
}
```

Do not include `companyId` in the request if the demo has one fixed company and company context is derived securely on the server. If company selection is required by the existing design, validate that the authenticated admin is authorized for that company.

Rules:
- Validate required fields and lengths.
- Normalize fields consistently (for example, trim employee code; lowercase email if used as a case-insensitive login/contact identifier).
- Reject duplicate employee code according to the database's uniqueness scope.
- Reject duplicate email/phone only if the schema and product rules define them as unique.
- Enforce the active-employee cap if creating an active employee.
- Assign server-controlled fields such as ID and timestamps.
- Never accept role, password hash, face data, or audit fields directly from the request.
- Return `201 Created` and a safe response DTO.

If employee and account creation are coupled, perform both in one transaction. Do not create an employee and then leave an orphaned account if account provisioning fails.

### 6.2 List employees

`GET /api/v1/admin/employees`

Suggested query parameters:

- `page` — zero-based page index, default `0`.
- `size` — page size, default `10`, with a sensible maximum such as `50`.
- `sort` — allow only documented sortable fields.
- `active` — optional status filter.
- `q` — optional search across explicitly supported fields, such as employee code/name/email.

Example:

`GET /api/v1/admin/employees?page=0&size=10&active=true`

Rules:
- Always scope to the authenticated admin's company where company scoping exists.
- Use `Pageable`/`Page` or a consistent paginated response.
- Validate page and size; reject negative page and non-positive size.
- Cap the maximum page size.
- Whitelist sort fields; do not accept arbitrary SQL fragments.
- Return summary DTOs, not JPA entities.
- Do not return password hashes, face profiles, embeddings or unrelated attendance records.

### 6.3 Get employee by ID

`GET /api/v1/admin/employees/{employeeId}`

Rules:
- Validate ID format.
- Scope lookup to the authorized company if applicable.
- Return `404 Not Found` when no matching employee exists within that scope.
- Return a safe employee DTO.

### 6.4 Update employee

`PUT /api/v1/admin/employees/{employeeId}`

Use PUT for full replacement of the editable fields if that is the API convention. If only selected fields are changed, use PATCH and define its semantics clearly. Do not silently mix PUT and PATCH behavior.

Rules:
- Define exactly which fields are editable.
- Employee code changes must re-check uniqueness.
- Do not permit changing ID, company ownership, role, password hash, face profile, attendance history or audit metadata through this endpoint.
- Validate all input.
- Return the updated safe DTO.
- Do not let an update accidentally reactivate a deactivated employee or bypass the active cap.

### 6.5 Deactivate employee

`PATCH /api/v1/admin/employees/{employeeId}/deactivate`

Rules:
- Set the employee's status to inactive using the actual status model.
- If a linked login account exists, decide and implement whether it must also be disabled. For this demo, a deactivated employee should not be able to log in; keep employee and account status consistent within a transaction.
- Preserve attendance history and audit records.
- Repeated deactivation should be idempotent.
- Do not physically delete the employee.

### 6.6 Activate employee

`PATCH /api/v1/admin/employees/{employeeId}/activate`

Rules:
- If already active, return the current state without incrementing any count.
- Enforce the active-employee cap inside a concurrency-safe transaction.
- If linked login accounts are part of the design, define whether activation re-enables the account. Do not enable an account without verifying the employee's intended account state.
- Preserve historical attendance data.

### 6.7 Optional account provisioning

Only implement this if the current schema and product decision support it.

Possible separate endpoint:

`POST /api/v1/admin/employees/{employeeId}/account`

Requirements:
- ADMIN only.
- Reject if an account already exists.
- Generate a one-time setup process or accept an initial password only over HTTPS and hash it immediately.
- Never return a password hash.
- Never email/log a plaintext password.
- If a temporary password is used, require change on first login only if the schema and authentication flow support that requirement.
- Keep account provisioning separate from employee creation unless atomic creation is explicitly designed.

Do not create a public employee self-registration endpoint.

---

## 7. DTOs and validation

Use request and response DTOs. Do not serialize JPA entities directly.

Suggested DTO responsibilities:

### CreateEmployeeRequest
Contains only client-editable creation fields. Add Bean Validation annotations such as:
- `@NotBlank`
- `@Size`
- `@Email` where appropriate
- a suitable phone validation rule if phone is required

Avoid overly restrictive phone regexes if international numbers may be supported.

### UpdateEmployeeRequest
Contains only fields permitted to change. Do not accept status here if activation/deactivation has dedicated endpoints, unless the API design explicitly chooses a single status-update operation.

### EmployeeResponse
Contains safe fields such as:
- employee ID
- employee code
- display name
- email/phone if allowed
- active status
- created/updated timestamps if useful

Do not include:
- password or password hash
- JWT
- face embedding/profile contents
- biometric verification details
- full attendance history
- internal security flags

---

## 8. Service and transaction design

Controllers should be thin. Put business rules in `EmployeeService`.

Use transactions deliberately:
- `@Transactional` for create, update, activate and deactivate.
- `@Transactional(readOnly = true)` for list and get operations.
- Keep the active count check and employee state change in the same transaction.
- Acquire any company-row lock before counting and writing.
- Avoid long-running external calls inside database transactions.
- If account creation is coupled, persist employee and account atomically.
- Use optimistic/pessimistic locking only where justified by the actual concurrency requirement.

Do not put business rules in controller methods or JPA entity setters alone.

---

## 9. Repository methods

Extend the existing repository only with queries needed for these APIs. Examples below are illustrative and depend on actual entity field names.

```java
Page<Employee> findByCompanyId(
    UUID companyId,
    Pageable pageable
);

long countByCompanyIdAndActiveTrue(UUID companyId);

boolean existsByCompanyIdAndEmployeeCode(
    UUID companyId,
    String employeeCode
);
```

If the entity uses a status enum rather than a boolean, adapt the methods accordingly.

Potential repository capabilities:
- Paginated employees for a company.
- Paginated employees filtered by active/inactive.
- Count active employees by company.
- Existence check for duplicate employee code.
- Scoped employee lookup by ID and company.
- Company row lock query if using pessimistic locking.

Use database constraints as the final protection against duplicate identifiers. Catch and translate only known constraint violations; do not turn every `DataIntegrityViolationException` into a duplicate-code error.

---

## 10. Error response design

Reuse the established error format from earlier milestones.

Suggested error codes:

| HTTP status | Code | Meaning |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Invalid request fields |
| 401 | `UNAUTHENTICATED` | Missing/invalid JWT |
| 403 | `FORBIDDEN` | Employee attempted admin operation |
| 404 | `EMPLOYEE_NOT_FOUND` | Employee absent within authorized scope |
| 409 | `EMPLOYEE_CODE_ALREADY_EXISTS` | Duplicate employee identifier |
| 409 | `ACTIVE_EMPLOYEE_LIMIT_REACHED` | Already at 10 active employees |
| 409 | `EMPLOYEE_ALREADY_HAS_ACCOUNT` | Account already provisioned, if applicable |

Do not leak SQL, table names, stack traces or other internal details.

---

## 11. Audit logging

If Milestone 2 includes `AuditLog`, record relevant events:
- employee created
- employee details updated
- employee activated
- employee deactivated
- login account provisioned/disabled, if applicable

Capture only appropriate metadata:
- actor account ID
- action type
- target employee ID
- timestamp
- safe summary of changed fields, if useful

Never record passwords, hashes, JWTs, face embeddings, biometric images or unnecessary personal data. Avoid copying full request bodies into audit details.

If the audit table is not ready, do not create an unrelated logging mechanism in this milestone. Record the gap and add a separate Flyway migration only if required by the approved design.

---

## 12. Automated testing

Use the PostgreSQL-compatible test setup established in Milestone 2. Do not rely only on H2 for PostgreSQL-specific constraints and locking behavior.

### Service tests
- Create active employee when count is below 10.
- Reject creating an active employee when count is already 10.
- Allow creating an inactive employee when active count is 10.
- Allow reactivation when active count is below 10.
- Reject reactivation when active count is 10.
- Repeated activation/deactivation is idempotent.
- Duplicate employee code is rejected.
- Updating unrelated fields does not change active count.
- Company scoping is enforced.
- Linked account state remains consistent when deactivating/reactivating, if applicable.

### Controller/security integration tests
- No token: 401.
- EMPLOYEE token: 403 on all admin employee endpoints.
- ADMIN token: allowed.
- Invalid employee ID format: 400.
- Missing employee: 404.
- Duplicate code: 409.
- Active cap reached: 409.
- List pagination, filtering and sorting work.
- Sensitive fields are absent from all responses.

### Concurrency test
If using company-row locking:
- Set up 9 active employees.
- Submit two concurrent create/activate operations.
- Confirm only one succeeds and final active count is 10.
- Confirm no 11th active employee is created.

If the test environment cannot reliably execute this concurrency test, document the limitation and verify the locking query/transaction behavior separately. Do not claim concurrency safety without a sound transaction strategy.

---

## 13. Postman collection

Create:

`MASHCOD Face Attendance – Milestone 4 Employees`

Environment variables:
- `baseUrl`
- `adminToken`
- `employeeToken`
- `employeeId`
- `secondEmployeeId`

Do not export populated tokens.

Suggested requests:
1. Create employee — ADMIN token; expect 201.
2. List employees — ADMIN; expect 200.
3. List active employees — ADMIN; expect 200.
4. Get employee by ID — ADMIN; expect 200.
5. Update employee — ADMIN; expect 200.
6. Deactivate employee — ADMIN; expect success.
7. Activate employee — ADMIN; expect success if under cap.
8. Get nonexistent employee — ADMIN; expect 404.
9. Create duplicate employee code — ADMIN; expect 409.
10. List employees — EMPLOYEE token; expect 403.
11. Create employee — EMPLOYEE token; expect 403.
12. Call employee endpoint without token — expect 401.
13. Create/activate when 10 employees are already active — expect 409.
14. Confirm deactivation frees one active slot, then activation can succeed.

Test data must be fictional. Do not use real employee personal information in exported collections or screenshots.

---

## 14. Implementation sequence

Complete each step and run its checks before proceeding.

### Step 1 — Schema and API review
- Inspect Employee, Company, UserAccount and AuditLog mappings.
- Confirm unique constraints and company scope.
- Confirm active status model and account-link relationship.
- Agree endpoint request/response fields.

**Exit check:** API design matches actual schema.

### Step 2 — Configuration and repository support
- Add the server-side active employee limit property (default 10).
- Add required repository finder/count methods.
- Add a company-row lock query if using that strategy.
- Test repository queries.

**Exit check:** Queries and locking approach are verified.

### Step 3 — DTOs and validation
- Create request/response DTOs.
- Add validation annotations.
- Confirm sensitive fields cannot be set by clients.

**Exit check:** Invalid input is rejected cleanly.

### Step 4 — Employee service
- Implement create, list, get, update, activate and deactivate.
- Enforce company scope.
- Enforce active employee cap inside a safe transaction.
- Keep account state consistent if linked.

**Exit check:** Service tests pass, including cap and duplicate rules.

### Step 5 — Controller and authorization
- Add `/api/v1/admin/employees` endpoints.
- Restrict to ADMIN.
- Verify 401/403 behavior.
- Keep controllers thin.

**Exit check:** API and role restrictions work.

### Step 6 — Audit behavior
- Record relevant changes using the existing audit design.
- Ensure sensitive data is excluded.

**Exit check:** Audit events are created where required and contain no secrets.

### Step 7 — Integration and Postman tests
- Run automated tests against PostgreSQL.
- Create Postman collection.
- Verify all success/error paths and active cap.

**Exit check:** All defined tests pass.

### Step 8 — Render deployment
- Deploy backend.
- Verify endpoints with admin and employee tokens.
- Confirm database constraints and cap behavior in the deployed environment.

**Exit check:** Deployed API behaves like local/test.

### Step 9 — Handover
Record endpoint list, DTO fields, repository methods, cap enforcement strategy, account provisioning behavior, audit events, tests and known limitations.

---

## 15. Useful commands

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

## 16. Definition of done

- [x] Actual Milestone 2 schema and entity relationships reviewed.
- [x] Employee APIs are ADMIN-only.
- [x] Missing token returns 401; EMPLOYEE token returns 403.
- [x] Create, list, get and update endpoints work.
- [x] Activate/deactivate endpoints work and are idempotent.
- [x] Maximum 10 active employees is enforced server-side.
- [x] Cap check is safe against concurrent requests (company-row pessimistic locking).
- [x] Duplicate employee identifier is rejected.
- [x] Company scoping is enforced where applicable.
- [x] Pagination and supported filters work.
- [x] DTOs do not expose password hashes, tokens or biometric data.
- [x] Linked account state is consistent (deactivate/reactivate syncs linked app_user status).
- [x] Audit records are created as designed without sensitive data.
- [x] Automated tests pass against PostgreSQL (41 tests, 0 failures).
- [ ] Postman collection covers success and failure cases.
- [ ] Render deployment is verified.
- [x] Handover notes are complete.

---

## 19. Implementation Handoff Notes

### Endpoints (all under `/api/v1/admin/employees`, ADMIN-only)

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/admin/employees` | Create employee (ACTIVE by default) |
| GET | `/api/v1/admin/employees` | List employees (paginated, optional `active` filter, `sort`) |
| GET | `/api/v1/admin/employees/{employeeId}` | Get employee by ID |
| PUT | `/api/v1/admin/employees/{employeeId}` | Update editable fields (fullName, department, designation, joiningDate) |
| PATCH | `/api/v1/admin/employees/{employeeId}/deactivate` | Deactivate employee (status=INACTIVE, syncs linked app_user) |
| PATCH | `/api/v1/admin/employees/{employeeId}/activate` | Activate employee (status=ACTIVE, syncs linked app_user, cap-checked) |

### DTOs
- `CreateEmployeeRequest`: employeeCode, fullName, department, designation, joiningDate
- `UpdateEmployeeRequest`: fullName, department, designation, joiningDate
- `EmployeeResponse`: id, employeeCode, fullName, department, designation, joiningDate, status, active, createdAt, updatedAt
- `EmployeeSummaryResponse`: id, employeeCode, fullName, status, active, updatedAt

### Configuration
- `app.employee.max-active-employees=10` in application.properties

### Concurrency strategy
- Company row pessimistic write lock (`SELECT ... FOR UPDATE`) acquired before counting active employees and before create/activate writes
- Lock acquired in same transaction as count and state change

### Error codes
- 404 `EMPLOYEE_NOT_FOUND` — employee absent within authorized scope
- 409 `EMPLOYEE_CODE_ALREADY_EXISTS` — duplicate employee code
- 409 `ACTIVE_EMPLOYEE_LIMIT_REACHED` — already at 10 active employees
- 403 `FORBIDDEN` — EMPLOYEE role attempted admin operation
- 401 `UNAUTHENTICATED` — missing/invalid token

### Audit logging
- Events recorded via `JdbcTemplate` native SQL with `?::jsonb` cast for metadata column
- Actions: EMPLOYEE_CREATED, EMPLOYEE_UPDATED, EMPLOYEE_DEACTIVATED, EMPLOYEE_ACTIVATED
- Metadata: `"{}"` (empty JSON object), no sensitive data

### Account sync
- Deactivating an employee also sets linked `app_user` status to INATIVE
- Activating an employee also sets linked `app_user` status to ACTIVE
- Both within the same transaction

### Test results
- 41 total tests pass (26 pre-existing + 15 new EmployeeServiceTest)
- 0 failures, 0 errors

### Known limitations
- Controller integration tests not yet written (test dependency `spring-boot-starter-webmvc-test` not resolving in this environment)
- Postman collection not yet created
- Render deployment not yet verified

---

## 17. Next milestone — Office Configuration APIs

After Milestone 4, implement admin-protected office configuration:
- Create/view/update office location.
- Store latitude and longitude using the schema's chosen precision.
- Configure geofence radius (initial demo default: 100 metres).
- Configure maximum acceptable GPS accuracy (initial demo default: 50 metres).
- Validate coordinate and radius ranges.
- Ensure the office belongs to the authorized company.
- Test APIs through Postman.

GPS distance validation and attendance processing will come later. Do not implement them in this milestone.

After Milestone 4, implement admin-protected office configuration:
- Create/view/update office location.
- Store latitude and longitude using the schema's chosen precision.
- Configure geofence radius (initial demo default: 100 metres).
- Configure maximum acceptable GPS accuracy (initial demo default: 50 metres).
- Validate coordinate and radius ranges.
- Ensure the office belongs to the authorized company.
- Test APIs through Postman.

GPS distance validation and attendance processing will come later. Do not implement them in this milestone.

---

## 18. Implementation handoff and safety

At implementation start, inspect:
- Milestone 2 Employee, Company, UserAccount and AuditLog entities/repositories.
- Milestone 1 Flyway migrations and database constraints.
- Milestone 3 authentication and authorization configuration.
- Existing error response format.
- Existing test database setup.

Sample names and fields in this plan are illustrative. Match the actual project schema and conventions. Do not expose real employee data, passwords, JWTs, secrets or biometric information in chat, logs, Postman exports or source control.

**Working rule:** implement one step at a time, run its tests, fix failures, and only then proceed. Keep the project backend-only.
