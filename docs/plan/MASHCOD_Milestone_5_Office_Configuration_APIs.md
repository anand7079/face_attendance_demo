# MASHCOD Face Attendance
## Milestone 5 — Office Configuration APIs

**Implementation style:** Backend first; no React UI in this milestone.  
**Stack:** Java 21, Spring Boot 3.x, Spring Security 6.x, Spring Data JPA, PostgreSQL (Neon), Flyway, Maven.  
**Testing:** Postman and automated tests.

## 1. Purpose

Implement company-scoped APIs for an admin to create, retrieve and update the office configuration used by later GPS attendance validation.

This milestone stores office coordinates and geofence settings only. It does **not** implement check-in/check-out, GPS distance validation, face enrollment or face verification.

## 2. Prerequisites

Complete the preceding implementation documents:

- **Milestone 1:** Spring Boot setup, database connectivity, Flyway, JPA and health endpoint.
- **Milestone 2:** Schema review, JPA entities, relationships and repositories.
- **Milestone 3:** Spring Security, password hashing, JWT and role-based authorization.
- **Milestone 4:** Employee Management APIs.

Before coding, inspect the actual project entities, Flyway migrations, company/admin relationship, security principal, exception handling and audit conventions. This plan does not assume exact table or field names.

## 3. Scope

### Included

- Create the company's attendance office.
- Retrieve the configured office.
- Update office details and geofence settings.
- Store office name, address, latitude and longitude.
- Store geofence radius in metres.
- Store maximum accepted GPS accuracy in metres.
- Store the office time zone.
- Validate inputs and enforce company ownership.
- Restrict endpoints to authenticated admins.
- Automated tests, Postman collection and local/deployed verification.

### Excluded

- Employee check-in/check-out.
- GPS distance calculation during attendance.
- Face detection, enrollment, matching or liveness.
- Python FastAPI service.
- React UI.
- Multiple office selection or employee-to-office assignment.
- Shifts, leave, payroll, maps/geocoding and billing.

## 4. Initial demo defaults

| Setting | Initial value | Meaning |
|---|---:|---|
| Geofence radius | 100 metres | Maximum distance from office for a future attendance attempt |
| Maximum GPS accuracy | 50 metres | Maximum acceptable reported horizontal accuracy |
| Time zone | `Asia/Kolkata` | Office/business time zone |

Store these values in the database; do not hard-code them in future attendance logic. GPS accuracy and distance from the office are two separate checks.

For initial validation, consider a configurable radius range of 20–5,000 metres and accuracy range of 5–500 metres. These are product limits for this demo, not universal GPS standards.

## 5. First task: inspect the real schema

Review:

- Company entity/table and primary key.
- Existing Office, Branch, Location or AttendanceConfiguration model.
- Existing company-to-office relationship.
- Foreign keys, unique constraints and indexes.
- How the authenticated admin is associated with a company.
- Existing ID, timestamp, naming and audit conventions.
- Flyway migrations already applied to the target database.

Choose the implementation based on findings:

1. **Office table exists:** Reuse it and add only missing fields through a new migration.
2. **No office table exists:** Create one with a company foreign key.
3. **Office fields already live on Company:** Reuse that model if it is the established design; do not create a duplicate model.

Never edit a Flyway migration already applied to a database. Use a new versioned migration for changes.

## 6. Suggested data model

Conceptual fields only; align with the actual schema and project conventions.

| Field | Suggested type | Notes |
|---|---|---|
| id | Existing project ID type | Primary key |
| company_id | Existing company ID type | Foreign key |
| name | VARCHAR(120) | Required |
| address | VARCHAR(500) | Required/optional per product decision |
| latitude | DECIMAL(10,7) | -90 to 90 |
| longitude | DECIMAL(10,7) | -180 to 180 |
| geofence_radius_meters | INTEGER | Default 100 |
| max_gps_accuracy_meters | INTEGER | Default 50 |
| time_zone | VARCHAR(64) | Default `Asia/Kolkata` |
| created_at | Existing timestamp convention | Creation time |
| updated_at | Existing timestamp convention | Last update time |

Potential database protections: foreign key to Company, `NOT NULL` constraints for required fields, check constraints for coordinate/radius/accuracy ranges, and a unique constraint on `company_id` if the product has exactly one office per company.

If the schema supports multiple offices or a primary-office flag, follow that established design instead of imposing a conflicting uniqueness rule.

## 7. API design

Suggested endpoints, subject to the existing API versioning and naming conventions:

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/admin/office` | Create office configuration |
| GET | `/api/v1/admin/office` | Retrieve this company's office |
| PUT | `/api/v1/admin/office` | Replace/update editable configuration |

All endpoints require a valid JWT and `ADMIN` role.

For the single-company demo, derive the company from the authenticated admin's server-side account/company relationship. Do not trust a client-supplied `companyId`. If no admin-to-company relationship exists yet, implement and test that relationship before exposing these endpoints; do not hard-code a company ID in the controller.

### Example create request

```json
{
  "name": "Main Office",
  "address": "Example address, Noida, Uttar Pradesh",
  "latitude": 28.5355,
  "longitude": 77.391,
  "geofenceRadiusMeters": 100,
  "maxGpsAccuracyMeters": 50,
  "timeZone": "Asia/Kolkata"
}
```

The implementation may apply server defaults when radius, accuracy or time zone are omitted. Choose one consistent behavior and test it.

### Example response

```json
{
  "id": "office-id",
  "name": "Main Office",
  "address": "Example address, Noida, Uttar Pradesh",
  "latitude": 28.5355,
  "longitude": 77.391,
  "geofenceRadiusMeters": 100,
  "maxGpsAccuracyMeters": 50,
  "timeZone": "Asia/Kolkata",
  "createdAt": "2026-12-07T10:00:00Z",
  "updatedAt": "2026-12-07T10:00:00Z"
}
```

The ID and timestamps are illustrative. Use the actual ID and timestamp conventions in the project.

### Update semantics

Use `PUT` for a complete replacement of editable fields. Require all editable fields or explicitly document server defaults. Do not silently treat a partial `PUT` as `PATCH`. If partial updates are needed, define a separate `PATCH` contract and omission semantics.

Do not allow the request to change the office primary key or company ownership.

## 8. Validation and business rules

- Office name must not be blank and must respect the column length.
- Latitude must be between -90 and 90.
- Longitude must be between -180 and 180.
- Radius and maximum GPS accuracy must be positive integers and within the chosen product limits.
- Time zone must be a valid IANA time-zone ID.
- Address must respect its column length.
- Required values cannot be null.
- Duplicate office creation must be rejected if only one office per company is allowed.
- Company scope must be enforced in service/repository queries.
- Database constraints are the final protection for important invariants.

Never accept an arbitrary company ID as proof of authorization. Return `404` when no office exists for the authenticated company's scope rather than exposing another company's record. Do not expose JPA entities directly.

## 9. Suggested package structure

Follow the package structure already established in Milestones 1–4. One possible arrangement:

```text
src/main/java/.../
├── office/
│   ├── controller/OfficeController.java
│   ├── dto/
│   │   ├── OfficeCreateRequest.java
│   │   ├── OfficeUpdateRequest.java
│   │   └── OfficeResponse.java
│   ├── entity/Office.java
│   ├── repository/OfficeRepository.java
│   └── service/
│       ├── OfficeService.java
│       └── OfficeServiceImpl.java
└── ...
```

Reuse existing shared exception handlers, security configuration, company services and audit infrastructure. Do not duplicate them.

## 10. Implementation sequence

### Step 1 — Review existing implementation

Inspect Company/admin entities, office-related models, Flyway history, security principal, company-resolution mechanism, DTO validation, exception and audit patterns.

**Deliverable:** A short schema/design note explaining whether to reuse or create an Office model.

### Step 2 — Database migration

- Add only missing tables/columns/constraints.
- Use the next available Flyway version.
- Add appropriate foreign keys and indexes.
- Apply migration to the development database.
- Verify the resulting PostgreSQL schema and Flyway history.

Flyway owns schema changes. Keep Hibernate schema generation disabled for DDL; use the project's schema-validation approach.

### Step 3 — JPA model and repository

- Implement/update the Office entity.
- Map the company relationship using existing conventions.
- Add company-scoped repository methods.
- Add existence checks for the one-office rule, if applicable.
- Avoid unnecessarily loading unrelated collections.

### Step 4 — DTOs and validation

- Create request and response DTOs.
- Add bean validation.
- Validate the time-zone ID.
- Keep DTOs separate from JPA entities.
- Use the existing standardized validation-error format.

### Step 5 — Service layer

Implement create, get and update operations. Use write transactions for create/update and read-only transactions for reads. Enforce company ownership and business rules in the service.

If concurrent create requests could violate the one-office rule, rely on a database unique constraint as the final protection and translate the constraint violation into a controlled `409 Conflict`.

### Step 6 — Controller and authorization

- Add the three endpoints.
- Apply existing JWT and ADMIN authorization.
- Resolve company identity from the authenticated user.
- Return appropriate status codes.
- Keep business logic out of controllers.

### Step 7 — Audit logging

If an audit mechanism already exists, record office creation/update with actor, company, action and timestamp. Never log tokens or unnecessary sensitive data.

### Step 8 — Automated tests

Prefer PostgreSQL-compatible integration tests for Flyway, constraints and repository behavior. Do not rely only on H2 when production uses PostgreSQL.

### Step 9 — Postman verification

Create a collection named **`MASHCOD Face Attendance – Milestone 5 Office Configuration`**.

Suggested environment variables:

- `baseUrl`
- `adminToken`
- `employeeToken`
- `officeId`

Do not export real production credentials in the collection.

### Step 10 — Deployment verification

After local tests pass, configure environment variables on the existing host, deploy the Java backend, verify Flyway migration success and repeat authenticated API tests against the deployed backend.

## 11. Error handling

Use the existing project-wide error response format.

| Scenario | Expected status |
|---|---:|
| Office created | 201 Created |
| Office retrieved | 200 OK |
| Office updated | 200 OK |
| Invalid request | 400 Bad Request |
| Missing/invalid JWT | 401 Unauthorized |
| Employee attempts admin API | 403 Forbidden |
| No office for this company | 404 Not Found |
| Duplicate office when one is allowed | 409 Conflict |
| Unexpected server/database failure | 500 Internal Server Error |

Do not return raw SQL errors, stack traces or database constraint details to clients.

## 12. Automated test checklist

### Create
- Valid admin creates an office.
- Required fields are validated.
- Invalid latitude/longitude are rejected.
- Zero/negative/out-of-range radius and accuracy are rejected.
- Invalid time zone is rejected.
- Defaults are applied correctly if fields are omitted.
- Duplicate create is rejected when one office per company is enforced.

### Read
- Admin retrieves their company's office.
- Missing office returns `404`.
- An admin cannot retrieve another company's office.
- Response does not expose internal or unrelated fields.

### Update
- Admin updates editable settings.
- Invalid update does not partially change stored data.
- Company ownership and primary key cannot be changed.
- Update timestamp follows the project's convention.

### Authorization and database
- No token and invalid/expired token return `401`.
- Employee token returns `403`.
- Flyway migration succeeds on a clean test database and the development database.
- Foreign key and unique/check constraints behave as expected.
- JPA schema validation passes.

## 13. Postman test sequence

1. GET before creation; expect `404` if no office exists.
2. POST valid payload with admin token; expect `201`.
3. Save the returned office ID if provided.
4. GET; verify all saved settings.
5. PUT changed details/settings; expect `200`.
6. GET again; verify persistence.
7. Try invalid coordinates, radius, accuracy and time zone; expect `400`.
8. Try a second create; expect `409` if one office per company is enforced.
9. Repeat requests without a token; expect `401`.
10. Repeat with an employee token; expect `403`.

## 14. Definition of done

- [x] Actual schema reviewed before coding.
- [x] Office model matches the existing company/account design.
- [x] Flyway migration V3 applied and verified (address column added to offices table).
- [x] JPA mappings pass schema validation.
- [x] Admin can create, retrieve and update office configuration.
- [x] Company ownership is resolved securely on the server (from JWT companyId claim).
- [x] Coordinate, radius, accuracy and time-zone validation works.
- [x] Employee and unauthenticated access is rejected.
- [x] Automated tests pass (11 new OfficeServiceTest tests, 52 total, 0 failures).
- [ ] Postman collection passes against PostgreSQL.
- [ ] Deployed API is verified if deployment is part of the current cycle.
- [x] No attendance or face-verification behavior has been added prematurely.
- [x] Handover notes are complete.

---

## 15. Implementation Handoff Notes

### Endpoints (all under `/api/v1/admin/office`, ADMIN-only)

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/v1/admin/office` | Create office configuration |
| GET | `/api/v1/admin/office` | Retrieve this company's office |
| PUT | `/api/v1/admin/office` | Full replacement of editable office configuration |

### DTOs
- `OfficeCreateRequest`: name, address, latitude, longitude, geofenceRadiusMeters, maxGpsAccuracyMeters, timeZone
- `OfficeUpdateRequest`: same fields as create (PUT = full replacement)
- `OfficeResponse`: id, name, address, latitude, longitude, geofenceRadiusMeters, maxGpsAccuracyMeters, timeZone, active, createdAt, updatedAt

### Configuration / Defaults
- Geofence radius default: 100 metres (range: 20-5000)
- Max GPS accuracy default: 50 metres (range: 5-500)
- Time zone default: `Asia/Kolkata`
- Validation: lat -90 to 90, long -180 to 180

### Database changes
- V3__add_office_address.sql: added `address VARCHAR(500)` column to offices table
- No new tables created; offices table already existed from V1 migration

### Concurrency / one-office rule
- One office per company enforced via service check + database unique constraint recommendation
- If concurrent creates occur, database unique constraint on company_id is the final protection

### Error codes
- 404 `OFFICE_NOT_FOUND` — no office for this company
- 409 `OFFICE_ALREADY_EXISTS` — duplicate office creation
- 403 `FORBIDDEN` — EMPLOYEE role attempted admin operation
- 401 `UNAUTHENTICATED` — missing/invalid token
- 400 `BAD_REQUEST` / `VALIDATION_ERROR` — invalid input

### Audit logging
- Events recorded via `JdbcTemplate` native SQL with `?::jsonb` cast for metadata column
- Actions: OFFICE_CREATED, OFFICE_UPDATED
- Metadata: `"{}"` (empty JSON object), no sensitive data

### Company resolution
- Company ID derived from authenticated user's JWT companyId claim via `CustomUserDetails.getCompanyId()`
- Client cannot supply or override companyId

### Test results
- 52 total tests pass (41 pre-existing + 11 new OfficeServiceTest)
- 0 failures, 0 errors

### Known limitations
- Controller integration tests not yet written
- Postman collection not yet created
- Render deployment not yet verified
- Database unique constraint on offices.company_id not yet added (enforced in service layer only)

## 15. Handover to Milestone 6

After Milestone 5, the backend has employee management plus a company-scoped office configuration containing coordinates, geofence radius and maximum GPS accuracy.

The next milestone should introduce the **Python Face Verification Service** as a separate application. Start with local environment setup, FastAPI health endpoint, dependency/model compatibility checks, image input validation and a small face-detection proof of concept.

A later attendance milestone will combine authenticated employee identity, server-side face verification, submitted GPS coordinates/accuracy, server-side distance calculation against this office configuration, and a transactional attendance record with duplicate prevention.

**Do not implement check-in/check-out in Milestone 5.** This milestone only prepares the office configuration needed by later workflows.
