# MASHCOD Face Attendance

## Cloud Demo -- Backend, Database Design and Implementation Reference

**Document purpose:** This is the project reference for designing and
implementing the first cloud-hosted demonstration of MASHCOD Face
Attendance. Keep this document as the source of truth while implementing
the frontend, backend, AI service and deployment.

**Version:** 1.0\
**Demo target:** One company, one administrator, up to 10 employees\
**Hosting target:** Vercel + Render + Neon PostgreSQL\
**Cost target:** Use existing free-tier accounts for the prototype,
subject to current provider limits.

------------------------------------------------------------------------

# 1. Project overview

MASHCOD Face Attendance is a mobile-first employee attendance
application. An employee opens a web app/PWA on their phone, signs in,
and marks check-in or check-out after:

1.  The browser detects a face using MediaPipe.
2.  The browser captures a suitable face image/frame.
3.  The server verifies the face against the employee's enrolled face
    template using a Python face-verification service.
4.  The browser obtains GPS coordinates.
5.  Spring Boot validates that the employee is within the
    administrator-configured office radius.
6.  Spring Boot applies attendance rules and stores the event in
    PostgreSQL.

The administrator uses a web dashboard to configure the office
location/radius, register employees, enroll their faces, and review
attendance.

**Important security principle:** Browser-side face detection is only
for user experience and capture guidance. It is not proof of identity.
The server-side AI service performs the actual identity comparison.
Likewise, GPS coordinates are supplied by the browser and can be spoofed
on some devices; geofencing is a useful control, not cryptographic proof
of physical presence.

## 1.1 Demo scope

Included: - One demo company/tenant. - One administrator account. - Up
to 10 active employees. - Employee and administrator login. - Employee
profile management. - Face enrollment and server-side face
verification. - Admin-configurable office latitude, longitude and
allowed radius in metres. - GPS-based check-in and check-out. -
Attendance event history and daily/monthly summaries. - Manual
attendance correction by admin with an audit trail. - Responsive mobile
employee experience and desktop admin dashboard.

Not included in the first demo: - Multiple companies / SaaS
multi-tenancy. - Subscription billing and payment gateway. - Payroll
processing. - Leave approval workflows. - Shift rosters and complex
overtime. - Native Android/iOS applications. - Multiple office
branches. - CCTV integration. - Guaranteed anti-spoofing or certified
liveness detection.

## 1.2 Hosting

  -----------------------------------------------------------------------
  Component               Hosting                 Responsibility
  ----------------------- ----------------------- -----------------------
  React + Vite PWA        Vercel                  Employee and admin
                                                  interface

  Spring Boot API         Render                  Authentication,
                                                  authorization, rules,
                                                  attendance, database
                                                  access

  Python FastAPI          Render                  Face embedding
                                                  generation and matching

  PostgreSQL              Neon                    Persistent application
                                                  data
  -----------------------------------------------------------------------

Use HTTPS for all public endpoints. Browser camera and geolocation APIs
require a secure context; deployed Vercel URLs use HTTPS.

Free-tier services may sleep, restart, have memory/CPU limits, or change
their quotas. Test the selected face model on the actual Render instance
before committing to it. Do not assume that a model will fit within the
free instance's memory.

------------------------------------------------------------------------

# 2. System architecture

``` text
Employee mobile browser / Admin browser
                 |
                 v
       React + Vite PWA (Vercel)
       - Login and session UI
       - MediaPipe face detection
       - Camera capture
       - Browser geolocation
       - Admin dashboard
                 |
                 | HTTPS + access token
                 v
       Spring Boot REST API (Render)
       - Authentication / authorization
       - Employee and office settings
       - Attendance rules
       - GPS distance calculation
       - Calls AI service
       - Persists data
            |              |
            |              | Internal service-to-service HTTPS
            v              v
      Neon PostgreSQL   Python FastAPI (Render)
                        - Validate image payload
                        - Generate face embedding
                        - Compare with enrolled template
                        - Return match score/result
```

## 2.1 Trust boundaries

-   React is an untrusted client. Never trust an employee ID, role,
    attendance status, face-match result, or office distance calculated
    only by the browser.
-   Spring Boot is the authority for attendance decisions.
-   Python is the authority for face comparison, but Spring Boot must
    authenticate requests to the AI service and interpret its result.
-   The database is private to backend services. Never expose Neon
    credentials in React environment variables.
-   Do not expose the AI service as an unauthenticated public endpoint.
    Protect it with a service-to-service secret or equivalent
    authentication.
-   Never put passwords, database credentials, AI service secrets, or
    JWT signing secrets in frontend variables.

## 2.2 Request flow: check-in

1.  Employee authenticates with Spring Boot.
2.  React requests a short-lived attendance verification session
    (optional but recommended).
3.  Browser obtains current GPS coordinates and accuracy.
4.  MediaPipe detects a face and guides the user to position it
    correctly.
5.  React captures a frame/image and sends it with GPS data to Spring
    Boot.
6.  Spring Boot verifies the access token and derives the employee
    identity from the token, not from a client-supplied employee ID.
7.  Spring Boot checks GPS accuracy and calculates distance to the
    configured office coordinates.
8.  If outside the configured radius or GPS accuracy is unacceptable,
    reject the attempt with a clear reason.
9.  Spring Boot sends the image to the protected Python service for face
    verification.
10. Python compares the live face embedding with the enrolled template
    and returns match status and score.
11. Spring Boot checks attendance state and duplicate/idempotency rules.
12. Spring Boot inserts the attendance event and returns the result.
13. React displays success or a specific failure message.

**Order of checks:** Cheap checks (authentication, request validation,
GPS range) should happen before expensive AI inference. The exact order
can be adjusted to avoid revealing sensitive biometric information.

## 2.3 Request flow: check-out

Use the same verification flow as check-in. Spring Boot then checks that
the employee has an open check-in and no completed check-out for the
current attendance workday. It records the checkout event and calculates
elapsed time. Do not allow the client to submit its own final
working-hours value.

------------------------------------------------------------------------

# 3. Backend project design

## 3.1 Suggested repository

Repository: `mashcod-attendance-backend`

``` text
mashcod-attendance-backend/
├── pom.xml
├── Dockerfile
├── README.md
├── src/
│   ├── main/
│   │   ├── java/com/mashcod/attendance/
│   │   │   ├── AttendanceApplication.java
│   │   │   ├── config/
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   ├── CorsConfig.java
│   │   │   │   └── AiServiceConfig.java
│   │   │   ├── security/
│   │   │   │   ├── JwtAuthenticationFilter.java
│   │   │   │   ├── JwtService.java
│   │   │   │   └── CustomUserDetailsService.java
│   │   │   ├── auth/
│   │   │   │   ├── AuthController.java
│   │   │   │   ├── AuthService.java
│   │   │   │   └── dto/
│   │   │   ├── employee/
│   │   │   │   ├── EmployeeController.java
│   │   │   │   ├── EmployeeService.java
│   │   │   │   ├── EmployeeRepository.java
│   │   │   │   ├── Employee.java
│   │   │   │   └── dto/
│   │   │   ├── office/
│   │   │   │   ├── OfficeController.java
│   │   │   │   ├── OfficeService.java
│   │   │   │   ├── Office.java
│   │   │   │   └── dto/
│   │   │   ├── face/
│   │   │   │   ├── FaceVerificationController.java
│   │   │   │   ├── FaceServiceClient.java
│   │   │   │   └── dto/
│   │   │   ├── attendance/
│   │   │   │   ├── AttendanceController.java
│   │   │   │   ├── AttendanceService.java
│   │   │   │   ├── AttendanceRepository.java
│   │   │   │   ├── AttendanceEvent.java
│   │   │   └── admin/
│   │   │       ├── DashboardController.java
│   │   │       └── DashboardService.java
│   │   ├── resources/
│   │   │   ├── application.yml
│   │   │   └── db/migration/
│   │   │       ├── V1__create_users_and_employees.sql
│   │   │       ├── V2__create_offices.sql
│   │   │       ├── V3__create_face_profiles.sql
│   │   │       ├── V4__create_attendance_events.sql
│   │   │       └── V5__create_audit_logs.sql
│   └── test/
└── .gitignore
```

This is a suggested structure, not a requirement to create every class
on day one. Keep controllers thin, put business rules in services, and
use repositories for persistence.

## 3.2 Suggested dependencies

Use a supported Java LTS version available in your deployment
environment (Java 21 is a reasonable baseline) and a compatible Spring
Boot release.

Maven dependencies: - `spring-boot-starter-web` -
`spring-boot-starter-validation` - `spring-boot-starter-security` -
`spring-boot-starter-data-jpa` - `spring-boot-starter-actuator` -
PostgreSQL JDBC driver - Flyway core and the PostgreSQL Flyway database
module compatible with the selected Flyway version - JWT library (for
example, a maintained JJWT release) or Spring Security OAuth2 Resource
Server JWT support - Lombok (optional) - Spring Boot test dependencies

Use Maven Wrapper (`mvnw`) so the build uses a consistent Maven version.

## 3.3 Configuration through environment variables

Do not commit secrets. Configure these in Render:

``` properties
SPRING_PROFILES_ACTIVE=prod
PORT=10000
DB_URL=jdbc:postgresql://<neon-host>/<database>?sslmode=require
DB_USERNAME=<neon-user>
DB_PASSWORD=<neon-password>
JWT_SECRET=<long-random-secret>
AI_SERVICE_URL=https://<python-service-host>
AI_SERVICE_SECRET=<service-to-service-secret>
APP_CORS_ORIGINS=https://<your-vercel-domain>
MAX_EMPLOYEES=10
```

The exact Render port is normally injected through `PORT`; configure the
Spring Boot server to read it, for example `server.port=${PORT:8080}`.
Use Render's actual assigned port/environment conventions.

For Neon, use the connection string and SSL settings shown in the Neon
dashboard. Keep the database URL, username and password in Render
environment variables only.

## 3.4 API design

Base path: `/api/v1`

### Authentication

  -----------------------------------------------------------------------------
  Method            Endpoint          Access                  Purpose
  ----------------- ----------------- ----------------------- -----------------
  POST              `/auth/login`     Public                  Authenticate
                                                              admin or employee

  POST              `/auth/refresh`   Authenticated/refresh   Renew access
                                      token                   token if
                                                              refresh-token
                                                              flow is
                                                              implemented

  POST              `/auth/logout`    Authenticated           Revoke refresh
                                                              session if
                                                              implemented

  GET               `/auth/me`        Authenticated           Return current
                                                              user's profile
                                                              and role
  -----------------------------------------------------------------------------

Use short-lived access tokens. If refresh tokens are implemented, store
only hashed refresh-token values server-side and support revocation.
Passwords must be hashed with BCrypt or Argon2; never store plain-text
passwords.

### Employees (admin only unless specified)

  -----------------------------------------------------------------------------------------
  Method                  Endpoint                                  Purpose
  ----------------------- ----------------------------------------- -----------------------
  POST                    `/admin/employees`                        Create employee

  GET                     `/admin/employees`                        List employees

  GET                     `/admin/employees/{id}`                   Employee details

  PATCH                   `/admin/employees/{id}`                   Update employee

  PATCH                   `/admin/employees/{id}/status`            Activate/deactivate
                                                                    employee

  POST                    `/admin/employees/{id}/face-enrollment`   Enroll or replace face
                                                                    template
  -----------------------------------------------------------------------------------------

Enforce the maximum of 10 active employees on the server, inside a
transaction or with appropriate locking so concurrent requests cannot
exceed the limit.

### Office configuration (admin only)

  Method   Endpoint          Purpose
  -------- ----------------- -----------------------------------------
  GET      `/admin/office`   Read office settings
  PUT      `/admin/office`   Set office name, coordinates and radius

Fields: - `officeName` - `latitude` - `longitude` -
`allowedRadiusMeters` - `maxGpsAccuracyMeters` - `timezone`

For the demo, configure one office. Validate latitude (-90 to 90),
longitude (-180 to 180), radius (for example, 50--500 metres) and GPS
accuracy threshold.

### Attendance (employee)

  -------------------------------------------------------------------------
  Method                  Endpoint                  Purpose
  ----------------------- ------------------------- -----------------------
  POST                    `/attendance/check-in`    Verify face and
                                                    location, then check in

  POST                    `/attendance/check-out`   Verify face and
                                                    location, then check
                                                    out

  GET                     `/attendance/my`          Employee's own history

  GET                     `/attendance/my/today`    Employee's current
                                                    workday status
  -------------------------------------------------------------------------

The employee identity must come from the authenticated principal. Do not
accept a trusted `employeeId` in the request body.

Example request (illustrative; use multipart form-data for the image):

``` json
{
  "latitude": 28.000000,
  "longitude": 77.000000,
  "accuracyMeters": 18.5,
  "clientCapturedAt": "2026-12-07T09:01:00+05:30",
  "idempotencyKey": "client-generated-unique-value"
}
```

Attach the captured image as a multipart file field named `image`. Treat
the device timestamp as diagnostic only; the server timestamp is
authoritative.

### Admin attendance and reports

  -------------------------------------------------------------------------------------------
  Method                  Endpoint                                    Purpose
  ----------------------- ------------------------------------------- -----------------------
  GET                     `/admin/attendance/daily?date=YYYY-MM-DD`   Daily attendance
                                                                      overview

  GET                     `/admin/attendance?from=...&to=...`         Filtered attendance
                                                                      events

  GET                     `/admin/reports/monthly?month=YYYY-MM`      Monthly summary

  POST                    `/admin/attendance/{eventId}/correction`    Correct a record with
                                                                      reason and audit trail
  -------------------------------------------------------------------------------------------

Add pagination and sensible maximum date ranges to report endpoints.

## 3.5 Standard response format

Success:

``` json
{
  "success": true,
  "message": "Check-in recorded",
  "data": {
    "eventType": "CHECK_IN",
    "serverTimestamp": "2026-12-07T09:02:14+05:30",
    "distanceMeters": 42.7
  }
}
```

Error:

``` json
{
  "success": false,
  "message": "You are outside the permitted office radius",
  "code": "OUTSIDE_GEOFENCE"
}
```

Suggested error codes: - `INVALID_CREDENTIALS` - `ACCOUNT_INACTIVE` -
`EMPLOYEE_LIMIT_REACHED` - `FACE_NOT_DETECTED` - `FACE_NOT_MATCHED` -
`FACE_SERVICE_UNAVAILABLE` - `OUTSIDE_GEOFENCE` -
`GPS_ACCURACY_TOO_LOW` - `ALREADY_CHECKED_IN` - `NO_OPEN_CHECK_IN` -
`ALREADY_CHECKED_OUT` - `VALIDATION_ERROR`

Do not return raw face embeddings, stored templates, passwords, secrets,
or unnecessary biometric diagnostics to the browser.

------------------------------------------------------------------------

# 4. Database schema design

Use PostgreSQL with Flyway migrations. Use UUID primary keys for
public-facing records, `TIMESTAMPTZ` for event timestamps, and explicit
constraints/indexes.

The schema below is designed for one demo company but keeps a `company`
table so the product can later evolve toward multi-tenancy without a
complete redesign.

## 4.1 Entity relationship overview

``` text
companies
   |----< users
   |        |
   |        |---- employees (one-to-one for employee accounts)
   |
   |----< offices
   |
   |----< face_profiles >---- employees
   |
   |----< attendance_events >---- employees
   |
   |----< audit_logs >---- users
```

## 4.2 Table: companies

Purpose: Demo customer/company account.

  Column       Type           Rules
  ------------ -------------- -------------------
  id           UUID           Primary key
  name         VARCHAR(150)   Not null
  code         VARCHAR(40)    Unique
  status       VARCHAR(20)    ACTIVE / INACTIVE
  created_at   TIMESTAMPTZ    Not null
  updated_at   TIMESTAMPTZ    Not null

For the demo, insert one company through a controlled seed/bootstrap
process.

## 4.3 Table: users

Purpose: Login identity for administrators and employees.

  Column          Type           Rules
  --------------- -------------- -----------------------
  id              UUID           Primary key
  company_id      UUID           FK companies
  email           VARCHAR(180)   Unique within company
  password_hash   VARCHAR(255)   Not null
  role            VARCHAR(20)    ADMIN / EMPLOYEE
  status          VARCHAR(20)    ACTIVE / INACTIVE
  last_login_at   TIMESTAMPTZ    Nullable
  created_at      TIMESTAMPTZ    Not null
  updated_at      TIMESTAMPTZ    Not null

Recommended constraint: `UNIQUE(company_id, email)`. Normalize email to
lowercase before saving. Do not store plain-text passwords.

## 4.4 Table: employees

Purpose: Employee profile and employment status.

  Column          Type           Rules
  --------------- -------------- -----------------------
  id              UUID           Primary key
  company_id      UUID           FK companies
  user_id         UUID           FK users, unique
  employee_code   VARCHAR(40)    Unique within company
  full_name       VARCHAR(150)   Not null
  department      VARCHAR(100)   Nullable
  designation     VARCHAR(100)   Nullable
  joining_date    DATE           Nullable
  status          VARCHAR(20)    ACTIVE / INACTIVE
  created_at      TIMESTAMPTZ    Not null
  updated_at      TIMESTAMPTZ    Not null

Keep account status and employee status consistent in service logic.
Deactivation should prevent login and attendance, but preserve
historical attendance records.

## 4.5 Table: offices

Purpose: Configurable office geofence.

  Column                    Type            Rules
  ------------------------- --------------- -----------------------------
  id                        UUID            Primary key
  company_id                UUID            FK companies
  office_name               VARCHAR(120)    Not null
  latitude                  NUMERIC(10,7)   Not null
  longitude                 NUMERIC(10,7)   Not null
  allowed_radius_meters     INTEGER         Not null
  max_gps_accuracy_meters   INTEGER         Not null
  timezone                  VARCHAR(60)     Not null, e.g. Asia/Kolkata
  active                    BOOLEAN         Not null
  created_at                TIMESTAMPTZ     Not null
  updated_at                TIMESTAMPTZ     Not null

For this demo, enforce one active office per company in application
logic. Validate the coordinate ranges and a sensible radius range, such
as 50--500 metres. The admin should set the pin at the actual office
entrance/building, not an approximate city-centre location.

## 4.6 Table: face_profiles

Purpose: Store the employee's enrolled biometric template reference.

  Column                   Type            Rules
  ------------------------ --------------- -----------------------------------------
  id                       UUID            Primary key
  company_id               UUID            FK companies
  employee_id              UUID            FK employees, unique for active profile
  model_name               VARCHAR(100)    Not null
  model_version            VARCHAR(80)     Not null
  embedding_ciphertext     BYTEA or TEXT   Encrypted template
  encryption_key_version   VARCHAR(40)     Not null
  status                   VARCHAR(20)     ACTIVE / REVOKED
  enrolled_at              TIMESTAMPTZ     Not null
  updated_at               TIMESTAMPTZ     Not null

Design notes: - Store a face embedding, not a gallery of raw face
photos, wherever the chosen model and workflow allow. - Encrypt
biometric templates at application level before storing them. Keep
encryption keys outside the database, in Render secrets for the demo. -
Never log embeddings or captured images. - Face templates are
model-specific. Store model name/version so templates can be re-enrolled
if the model changes. - Provide a deletion/re-enrollment path.
Deactivating an employee should not silently retain biometric data
forever. - If temporary images are needed for enrollment, process in
memory and discard them; do not persist them unless there is a clear,
consented requirement.

## 4.7 Table: attendance_events

Purpose: Immutable attendance event history.

  Column                        Type            Rules
  ----------------------------- --------------- -------------------------------
  id                            UUID            Primary key
  company_id                    UUID            FK companies
  employee_id                   UUID            FK employees
  office_id                     UUID            FK offices
  event_type                    VARCHAR(20)     CHECK_IN / CHECK_OUT
  event_time                    TIMESTAMPTZ     Server-generated
  latitude                      NUMERIC(10,7)   Nullable, restrict access
  longitude                     NUMERIC(10,7)   Nullable, restrict access
  gps_accuracy_meters           NUMERIC(8,2)    Nullable
  distance_from_office_meters   NUMERIC(10,2)   Nullable
  face_match                    BOOLEAN         Not null
  face_match_score              NUMERIC(8,5)    Nullable
  verification_reference        VARCHAR(100)    Nullable
  idempotency_key               VARCHAR(100)    Not null
  source                        VARCHAR(20)     MOBILE_WEB / ADMIN_CORRECTION
  created_at                    TIMESTAMPTZ     Not null

Recommended constraints/indexes: - Unique
`(company_id, employee_id, idempotency_key)` to prevent duplicate
submission. - Index `(company_id, employee_id, event_time DESC)`. -
Index `(company_id, event_time DESC)`. - Validate allowed event
transitions in a database transaction and service layer. - Keep event
records immutable. Corrections should create an audit record and, where
appropriate, a compensating/correction record rather than silently
rewriting history.

Privacy note: precise coordinates are sensitive. Retain only what is
necessary for the attendance purpose, restrict admin access, and define
a retention period.

## 4.8 Table: audit_logs

Purpose: Record sensitive administrative changes.

  Column          Type           Rules
  --------------- -------------- --------------------------
  id              UUID           Primary key
  company_id      UUID           FK companies
  actor_user_id   UUID           FK users
  action          VARCHAR(80)    Not null
  entity_type     VARCHAR(60)    Not null
  entity_id       UUID           Nullable
  reason          VARCHAR(500)   Nullable
  metadata        JSONB          Avoid secrets/biometrics
  created_at      TIMESTAMPTZ    Not null

Record office-radius changes, employee activation/deactivation, face
re-enrollment/deletion and attendance corrections.

------------------------------------------------------------------------

# 5. Attendance and geofencing business rules

## 5.1 GPS validation

The browser requests location using the Geolocation API. Use high
accuracy where supported, with a reasonable timeout. The server
receives: - latitude - longitude - reported accuracy in metres - client
capture time (diagnostic only)

Spring Boot: 1. Validates coordinate ranges. 2. Rejects missing or
invalid accuracy. 3. Rejects a reading whose reported accuracy exceeds
the office's configured maximum. 4. Calculates the distance between the
submitted coordinates and office coordinates using the Haversine formula
or a tested geospatial library. 5. Accepts only if
`distance <= allowed_radius_meters`.

Suggested demo defaults: - Allowed radius: 100 metres, configurable by
admin. - Maximum GPS accuracy: 50 metres, configurable. - Office
timezone: `Asia/Kolkata`.

These are demo defaults, not universal recommendations. GPS accuracy
varies by device, building and environment. Show employees a useful
error and allow them to retry if accuracy is poor.

### Haversine formula

For two points with latitude/longitude in radians:

``` text
a = sin²(Δlat/2) + cos(lat1) * cos(lat2) * sin²(Δlon/2)
c = 2 * atan2(sqrt(a), sqrt(1-a))
distance = EarthRadiusMeters * c
```

Use an Earth radius of approximately 6,371,000 metres. Test known
coordinate pairs and boundary cases. The server---not React---must
calculate the authoritative distance.

## 5.2 Attendance state machine

``` text
NO_ATTENDANCE
    |
    | valid CHECK_IN
    v
CHECKED_IN
    |
    | valid CHECK_OUT
    v
CHECKED_OUT
```

Rules: - A second check-in while already checked in is rejected. - A
check-out without an open check-in is rejected. - A second check-out is
rejected. - Each event is recorded with server time. - A unique
idempotency key prevents accidental duplicate requests from retries. -
Use a transaction and lock or equivalent concurrency-safe strategy to
prevent simultaneous check-in requests from both succeeding. - Define
the workday boundary using the office timezone. For the first demo, use
a simple same-calendar-day workday and document that overnight shifts
are not supported. - If an employee forgets to check out, admin can
correct the record with a mandatory reason and audit entry.

## 5.3 Face verification

-   MediaPipe in React detects whether a face is present and can guide
    framing.
-   Capture a frame only after the face is sufficiently visible and
    appropriately positioned.
-   Send the image over HTTPS to Spring Boot.
-   Spring Boot calls the private Python API.
-   Python detects/aligns the face, creates an embedding and compares it
    with the enrolled employee template.
-   Python returns a match decision and score. Spring Boot applies the
    configured threshold and records the outcome.
-   The model and threshold must be evaluated using representative
    consenting test users. Do not choose a threshold solely because it
    makes the demo pass.
-   A face match is not the same as liveness. A photograph or replay
    attack may still be possible. Do not advertise robust liveness
    unless it is separately implemented and tested.

For a small demo, one face template per employee is sufficient. If the
model requires multiple enrollment samples, document and limit the
number.

------------------------------------------------------------------------

# 6. Security, privacy and responsible demo use

Face templates are biometric data. Treat them as highly sensitive even
in a demo.

Minimum safeguards: - Obtain clear, informed consent from every person
whose face is enrolled. - Explain what is collected, why, who can access
it, where it is processed, and when it is deleted. - Provide a
non-biometric/manual attendance alternative for the demo. - Use test
participants rather than collecting data from unsuspecting employees. -
Use HTTPS for frontend, API and AI service communication. - Store
password hashes only. - Keep database and service credentials in host
environment secrets. - Restrict admin APIs by role and company. -
Rate-limit login, face enrollment and verification endpoints. - Limit
image size and accepted image types; validate file content, not only
filename/MIME header. - Process images in memory and discard them after
verification unless temporary retention is specifically justified. -
Encrypt face embeddings at rest with a key stored outside Neon. - Do not
log face images, embeddings, passwords, JWTs or full GPS payloads. -
Provide a way to delete an employee and their biometric template. - Keep
audit logs for administrative actions. - Define a deletion/retention
period for attendance and location data before any real customer
deployment. - Do not use face recognition as the sole basis for
disciplinary action or salary deductions without human review and a
correction process.

This prototype is not a legal compliance certification. Before selling
or deploying to a real employer, review applicable Indian privacy,
employment and data-protection requirements and prepare customer-facing
notices, consent and data-processing terms.

------------------------------------------------------------------------

# 7. Python face service design

Repository: `mashcod-face-service`

Suggested structure:

``` text
mashcod-face-service/
├── app/
│   ├── main.py
│   ├── config.py
│   ├── api/
│   │   └── face_routes.py
│   ├── services/
│   │   ├── detector.py
│   │   ├── embedding.py
│   │   └── matcher.py
│   ├── schemas/
│   └── security/
├── requirements.txt
├── Dockerfile
└── README.md
```

Suggested internal endpoints: - `POST /internal/v1/face/enroll` --
generate an embedding for a new employee enrollment. -
`POST /internal/v1/face/verify` -- compare a live capture with an
enrolled template. - `GET /health` -- health check without exposing
secrets or model details.

Only Spring Boot should call internal face endpoints. Protect them with
a shared service secret or stronger service authentication. Do not allow
a browser to call the AI service directly.

Model selection must consider: - Commercial-use licence. - CPU-only
inference support. - Memory footprint within the actual Render plan. -
Accuracy and fairness evaluation. - Ability to encrypt and version
embeddings. - Model download/startup time.

Run a memory and cold-start test before selecting the model. A model
that works on a developer laptop may fail on a small free container.

------------------------------------------------------------------------

# 8. Frontend project responsibilities

Repository: `mashcod-attendance-frontend`

Suggested pages: - `/login` - `/employee/home` -
`/employee/attendance` - `/employee/history` - `/admin/dashboard` -
`/admin/employees` - `/admin/employees/new` - `/admin/office-settings` -
`/admin/attendance` - `/admin/reports`

Employee check-in screen: 1. Explain camera and location permissions. 2.
Request camera access only when the user starts enrollment or
attendance. 3. Detect face locally using MediaPipe. 4. Show framing
guidance. 5. Request GPS location. 6. Show location accuracy and whether
the device appears inside the configured office radius (informational
only; server makes final decision). 7. Submit capture and coordinates to
Spring Boot. 8. Display server response.

Admin pages: - Summary cards: present, absent, checked in, late (late
rules can be added later). - Employee list and activation state. - Face
enrollment status. - Office coordinates and radius settings. -
Daily/monthly attendance table and export.

Do not store face images, embeddings, access tokens or sensitive
attendance payloads in browser local storage. Prefer secure,
appropriately configured session handling. If JWTs are used in the
prototype, understand the XSS and token-storage trade-offs; use short
expiry and avoid persistent storage where possible.

------------------------------------------------------------------------

# 9. Implementation roadmap

Implement in small milestones. Complete and test each milestone before
moving to the next.

## Milestone 0 -- Repository and environment setup

-   Create the three GitHub repositories.
-   Decide package names and Java/Python versions.
-   Create local development environment.
-   Create Neon demo database.
-   Create Vercel and Render services only when the local app is ready.
-   Add `.gitignore` and environment-variable examples.

**Exit criteria:** All three projects build locally; no secrets
committed.

## Milestone 1 -- Spring Boot foundation and database

-   Create Spring Boot Maven project.
-   Configure PostgreSQL connection.
-   Configure Flyway.
-   Add V1--V5 migrations.
-   Create entities, repositories and basic health endpoint.
-   Seed one demo company and admin account securely.

**Exit criteria:** Application starts and Flyway creates the schema in
Neon; health endpoint works.

## Milestone 2 -- Authentication and authorization

-   Implement admin login.
-   Implement employee login.
-   Hash passwords.
-   Add role-based endpoint authorization.
-   Add `/auth/me`.
-   Add CORS for the exact Vercel domain.

**Exit criteria:** Admin cannot be impersonated by an employee;
protected endpoints reject unauthenticated requests.

## Milestone 3 -- Employee and office administration

-   Create/list/update/deactivate employees.
-   Enforce maximum 10 active employees.
-   Create office settings.
-   Validate coordinates, radius and GPS accuracy.
-   Add audit records for important admin actions.

**Exit criteria:** Admin can configure one office and manage up to 10
employees.

## Milestone 4 -- Python face service

-   Build FastAPI service.
-   Select a commercially usable lightweight model.
-   Implement enrollment and verification.
-   Protect internal endpoints.
-   Benchmark cold start, memory and inference time on Render free
    instance.
-   Add encrypted template storage integration through Spring Boot.

**Exit criteria:** A consenting test employee can enroll and later
verify; model fits the chosen hosting plan.

## Milestone 5 -- Mobile face and GPS workflow

-   Build responsive React PWA.
-   Integrate MediaPipe face detection.
-   Integrate camera capture.
-   Integrate browser geolocation.
-   Submit multipart image + location to Spring Boot.
-   Display useful error states.

**Exit criteria:** Test mobile browser can capture and submit a
verification attempt over HTTPS.

## Milestone 6 -- Attendance rules

-   Implement check-in/check-out state machine.
-   Add Haversine calculation.
-   Add GPS accuracy check.
-   Add idempotency and concurrency protection.
-   Store server timestamps and verification metadata.
-   Add admin correction with audit trail.

**Exit criteria:** Valid in-radius employee can check in/out;
outside-radius, face mismatch, duplicate and invalid transitions are
rejected.

## Milestone 7 -- Admin dashboard and reports

-   Daily attendance overview.
-   Employee attendance history.
-   Monthly summary.
-   CSV export.
-   Pagination and filters.

**Exit criteria:** Admin can review and export attendance for all demo
employees.

## Milestone 8 -- Cloud deployment and end-to-end testing

-   Deploy React to Vercel.
-   Deploy Spring Boot to Render.
-   Deploy Python service to Render.
-   Connect both backend services to Neon as appropriate.
-   Configure secrets and CORS.
-   Verify HTTPS, health checks, cold starts and memory.
-   Test on Android and desktop browsers.
-   Test service sleep/wake behaviour and database idle behaviour.

**Exit criteria:** A user outside the developer's Wi-Fi can use the full
demo using public HTTPS URLs.

------------------------------------------------------------------------

# 10. Testing checklist

### Authentication

-   Valid admin login.
-   Valid employee login.
-   Invalid password.
-   Inactive employee login.
-   Employee cannot call admin endpoints.
-   Expired/invalid token rejected.

### Employee management

-   Create 10 active employees.
-   Attempt to create an 11th active employee and verify rejection.
-   Deactivate one employee and test whether a replacement can be added.
-   Verify duplicate email and employee code are rejected.

### Face verification

-   Correct enrolled employee passes.
-   Different employee fails.
-   No face fails with a clear message.
-   Multiple faces are rejected for the demo workflow.
-   Oversized or invalid image is rejected.
-   AI service unavailable produces a safe error, not false attendance
    success.
-   Re-enrollment invalidates/replaces the old template correctly.

### GPS

-   Inside radius with good accuracy passes.
-   Outside radius fails.
-   Poor accuracy fails with retry guidance.
-   Missing permission is handled.
-   Invalid coordinates fail.
-   Boundary around configured radius is tested.
-   Server calculates distance independently of client display.

### Attendance

-   Check-in succeeds once.
-   Duplicate check-in fails.
-   Check-out without check-in fails.
-   Check-out succeeds after check-in.
-   Duplicate check-out fails.
-   Concurrent duplicate requests do not create duplicate events.
-   Server timestamp is used.
-   Admin correction requires reason and creates audit log.

### Deployment

-   Frontend works on mobile HTTPS.
-   Camera permission works.
-   GPS permission works.
-   Vercel can reach Spring Boot.
-   Spring Boot can reach Python service.
-   Spring Boot can connect to Neon.
-   Cold-start delay is handled in UI.
-   No secrets appear in browser bundles or logs.

------------------------------------------------------------------------

# 11. Deployment notes

## Vercel

-   Deploy the React/Vite repository.
-   Configure the production API base URL as a Vite environment
    variable, e.g. `VITE_API_BASE_URL`.
-   Only public configuration belongs in `VITE_` variables; they are
    bundled into browser code.
-   Configure SPA rewrite rules if needed for client-side routes.

## Render -- Spring Boot

-   Deploy from the backend GitHub repository.
-   Build with Maven Wrapper.
-   Use a Dockerfile or Render-supported Java build configuration.
-   Bind to the port provided by the platform.
-   Set database/JWT/AI service secrets in Render environment settings.
-   Configure CORS to the exact frontend origin.
-   Add a health endpoint.

## Render -- Python

-   Deploy the FastAPI Docker service.
-   Bind to `0.0.0.0` and the port provided by the platform.
-   Protect internal endpoints.
-   Avoid downloading a large model on every request; cache model files
    where the platform permits, while accounting for ephemeral
    filesystem behaviour.
-   Measure RAM and startup time. If the model cannot fit or reliably
    start, use a smaller appropriately licensed model or upgrade only
    when required.

## Neon

-   Create a dedicated demo project/database.
-   Use SSL connection settings.
-   Use a least-privilege database role for the application.
-   Run schema changes through Flyway.
-   Do not expose credentials to React.
-   Monitor free-tier storage, compute and transfer limits.

Free tiers are subject to provider policies and can change. Confirm
current limits in each provider dashboard before deployment. Free
hosting is appropriate for a low-volume demo, not a service-level
guarantee for a paying customer.

------------------------------------------------------------------------

# 12. Future customer subscription version

After the demo is validated, evolve the product deliberately:

1.  Add company onboarding and tenant isolation.
2.  Add subscription plans and employee limits.
3.  Add payment gateway and billing lifecycle.
4.  Add multiple office locations and shift settings.
5.  Add configurable attendance policies.
6.  Add customer-specific data retention and deletion controls.
7.  Add monitoring, backups, alerts and support processes.
8.  Move customers to suitable paid compute/database plans based on
    usage.
9.  Add stronger liveness and anti-spoofing only after testing and
    validation.
10. Provide customer contracts, privacy notices and data-processing
    terms.

For a real customer, do not share one demo database or one hard-coded
company configuration across customers. Every tenant query must be
scoped by authenticated company identity and tested for cross-tenant
access.

------------------------------------------------------------------------

# 13. Decisions fixed for this demo

  Decision                     Selected approach
  ---------------------------- ----------------------------------------
  Product                      MASHCOD Face Attendance
  Primary users                Office employees and one admin
  Employee limit               10 active employees
  Client                       React + Vite PWA
  Browser face detection       MediaPipe
  Identity verification        Server-side Python service
  Business API                 Java Spring Boot
  Database                     Neon PostgreSQL
  Frontend hosting             Vercel
  Backend hosting              Render
  AI hosting                   Render, only if lightweight model fits
  Location control             Admin-configurable GPS radius
  Initial radius               100 metres (configurable)
  Initial GPS accuracy limit   50 metres (configurable)
  Office timezone              Asia/Kolkata
  Demo companies               One
  Subscription/payment         Not in demo
  Hosting objective            Existing free tiers, subject to limits

# 14. First coding task

Start with **Milestone 1: Spring Boot foundation and database**.

Recommended first implementation sequence: 1. Generate the Spring Boot
Maven project. 2. Add dependencies and environment-based configuration.
3. Create the Neon database and verify connectivity. 4. Add Flyway
migrations for companies, users, employees, offices, face profiles,
attendance events and audit logs. 5. Add entities and repositories. 6.
Add a health endpoint. 7. Verify the schema and application startup. 8.
Commit and push the initial backend.

Do not begin face recognition until the backend can reliably connect to
Neon and the schema migrations are working.

**Reference rule for future implementation conversations:** Treat this
document's demo scope, technology choices, API contracts, database
entities and business rules as the baseline. If a design change becomes
necessary, update this reference before implementing dependent modules.
