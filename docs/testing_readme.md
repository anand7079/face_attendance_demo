# Java Backend Testing Guide

This guide walks through the local Postman flow: start the services, sign in as the administrator, create an employee, provision that employee's login account, configure the office, enroll the face, then verify attendance using the employee's own token.

## 1. Services and local URLs

| Service | Local URL | Purpose |
|---|---|---|
| Spring Boot API | `http://localhost:8080` | Authentication, employees, office, face enrollment and attendance decisions |
| Python face service | `http://localhost:8000` | Image processing, liveness, embeddings and face comparison |
| PostgreSQL | `localhost:5432` | Persistent application data |

Java runs Flyway migrations at startup. Start PostgreSQL first and make sure the database in `DB_URL` exists. The defaults in `application.properties` are `jdbc:postgresql://localhost:5432/face_attendance_demo`, username `postgres`, and password `postgres`; override them if your local database differs.

## 2. Start the Python face service

In PowerShell:

```powershell
Set-Location 'D:\workstation\python-face-service'
.\.venv\Scripts\Activate.ps1
uvicorn app.main:app --reload --port 8000
```

Confirm it is running at `http://localhost:8000/health`. Java's default `FACE_SERVICE_BASE_URL` is `http://localhost:8000`. The default Java and Python service API key is the development value `dev-api-key-change-me`; if you override it, configure the same value in both services.

## 3. Start the Java application

Configure these environment variables in the IDE run configuration or the shell before starting Java:

```text
ADMIN_BOOTSTRAP_EMAIL=admin@test.com
ADMIN_BOOTSTRAP_PASSWORD=<your-local-admin-password>
DB_URL=jdbc:postgresql://localhost:5432/face_attendance_demo
DB_USERNAME=postgres
DB_PASSWORD=<your-local-database-password>
FACE_SERVICE_BASE_URL=http://localhost:8000
FACE_SERVICE_API_KEY=dev-api-key-change-me
```

`ADMIN_BOOTSTRAP_EMAIL` and `ADMIN_BOOTSTRAP_PASSWORD` create the first admin only when that email is not already present for the demo company. Changing these variables later does not reset an existing admin password. Keep local passwords and production secrets out of source control.

In IntelliJ, run `com.mashcod.attendance.FaceAttendanceApplication`. Alternatively, run the Maven wrapper from the Java project directory:

```powershell
Set-Location 'D:\workstation\face_attendance_demo'
.\mvnw.cmd spring-boot:run
```

Check `http://localhost:8080/api/v1/health`. Open Swagger at `http://localhost:8080/api/v1/swagger-ui.html` if you want to inspect the live API schema.

## 4. Configure Postman

Create a Postman environment with these variables:

| Variable | Example / value |
|---|---|
| `baseUrl` | `http://localhost:8080` |
| `adminEmail` | `admin@test.com` |
| `adminPassword` | Set to your local bootstrap password; do not export it |
| `adminToken` | Copy from the admin login response |
| `employeeId` | Copy from employee creation response |
| `employeeEmail` | The email used when provisioning the account |
| `employeePassword` | The initial password supplied during provisioning |
| `employeeToken` | Copy from the employee login response |
| `officeLat` | Your configured office latitude |
| `officeLon` | Your configured office longitude |
| `idempotencyKey` | A fresh UUID for each new attendance attempt |

### Postman account reference

The following are user-provided account hints for locating the Postman account/team; they are not API credentials:

- Username/team name: `juli7079`
- Email hint: `851`
- Password hint: `general` (hint only; not the password)

For protected requests, set **Authorization → Bearer Token** to `{{adminToken}}` for admin operations or `{{employeeToken}}` for attendance.

## 5. Create an employee and provision their login

### 5.1 Log in as admin

Local demo admin credentials:

- Email: `admin@test.com`
- Password: `admin123`

```http
POST {{baseUrl}}/api/v1/auth/login
Content-Type: application/json
```

```json
{
  "email": "admin@test.com",
  "password": "admin123"
}
```

Copy `accessToken` to `adminToken`. The response's `user.role` should be `ADMIN`. You can confirm with:

```http
GET {{baseUrl}}/api/v1/auth/me
Authorization: Bearer {{adminToken}}
```

### 5.2 Create the employee record

```http
POST {{baseUrl}}/api/v1/admin/employees
Authorization: Bearer {{adminToken}}
Content-Type: application/json
```

```json
{
  "employeeCode": "EMP002",
  "fullName": "Julie Kumari",
  "department": "Engineering",
  "designation": "Developer",
  "joiningDate": "2024-01-15"
}
```

Expected: `201 Created`. Copy the response `id` into `employeeId`. Creating an employee record does **not** create a login account or populate `employees.user_id`.

### 5.3 Provision and link the employee login

```http
POST {{baseUrl}}/api/v1/admin/employees/{{employeeId}}/account
Authorization: Bearer {{adminToken}}
Content-Type: application/json
```

```json
{
  "email": "{{employeeEmail}}",
  "password": "{{employeePassword}}"
}
```

Use a valid, unused email and an initial password between 8 and 72 characters. Expected: `201 Created`, with `role: EMPLOYEE` and `status: ACTIVE`. Java hashes the password and links the new account to this employee in the same transaction; the response never includes the password.

Common account provisioning responses:

- `404 EMPLOYEE_NOT_FOUND`: the employee ID does not belong to this admin's company.
- `409 EMPLOYEE_ACCOUNT_ALREADY_EXISTS`: this employee already has a login.
- `409 ACCOUNT_EMAIL_ALREADY_EXISTS`: that email is already used in the company.
- `400`: invalid email/password or the employee is inactive.

## 6. Configure the office geofence

Attendance requires one office configuration. First check whether one already exists:

```http
GET {{baseUrl}}/api/v1/admin/office
Authorization: Bearer {{adminToken}}
```

If it returns `404 OFFICE_NOT_FOUND`, create it:

```http
POST {{baseUrl}}/api/v1/admin/office
Authorization: Bearer {{adminToken}}
Content-Type: application/json
```

```json
{
  "name": "Demo Office",
  "address": "Local test office",
  "latitude": {{officeLat}},
  "longitude": {{officeLon}},
  "geofenceRadiusMeters": 100,
  "maxGpsAccuracyMeters": 50,
  "timeZone": "Asia/Kolkata"
}
```

Use the actual test office coordinates. The service defaults the radius to 100 metres, maximum GPS accuracy to 50 metres, and timezone to `Asia/Kolkata` when those optional settings are omitted. The radius must be 20–5000 metres; GPS accuracy must be 5–500 metres.

For a predictable local test, send the same coordinates in the attendance request and set `gpsAccuracyMeters` to a value no greater than the configured maximum. To test an outside-geofence rejection, use coordinates beyond the configured radius.

## 7. Enroll the employee's face

Face enrollment is an admin operation. Use `adminToken`, not `employeeToken`:

```http
POST {{baseUrl}}/api/v1/admin/face/enroll/{{employeeId}}
Authorization: Bearer {{adminToken}}
```

In **Body → form-data**, add:

| Key | Type | Value |
|---|---|---|
| `file` | File | Select one clear face image |

Expected: `200 OK` with `profileId`, `employeeId`, model/version metadata and `status: ACTIVE`. Java sends the image to Python to generate an embedding, encrypts and stores the template, and records an audit entry. Enrollment is tied to `employeeId`, independently of the admin account.

The current Java file-size limit is 10 MB. Python also validates image format, size, face count and quality. If enrollment fails, check both Java and Python logs; Python's embedding endpoint should show a `200 OK` for a valid capture.

## 8. Log in as the employee

```http
POST {{baseUrl}}/api/v1/auth/login
Content-Type: application/json
```

```json
{
  "email": "{{employeeEmail}}",
  "password": "{{employeePassword}}"
}
```

Copy `accessToken` to `employeeToken`. Confirm `user.role` is `EMPLOYEE`. You may also call `/api/v1/auth/me` with this token. Attendance derives the employee from this token's account link; do not send an employee ID in the attendance request.

## 9. Verify attendance

```http
POST {{baseUrl}}/api/v1/attendance/face/verify
Authorization: Bearer {{employeeToken}}
```

In **Body → form-data**, add:

| Key | Type | Value |
|---|---|---|
| `file` | File | Select the current verification capture |
| `latitude` | Text | `{{officeLat}}` |
| `longitude` | Text | `{{officeLon}}` |
| `gpsAccuracyMeters` | Text | `10` (optional, recommended for this test) |
| `idempotencyKey` | Text | A new UUID, e.g. `{{$guid}}` |

Postman may insert its own multipart `Content-Type` boundary; do not manually replace that header. Java runs liveness first, then image/face checks and embedding generation, compares the probe to the employee's encrypted enrolled template, and applies the office geofence.

Expected successful response: `200 OK`:

```json
{
  "status": "VERIFIED",
  "faceMatch": true,
  "similarity": 0.74,
  "distanceFromOfficeMeters": 0.0,
  "reasonCode": null
}
```

The exact similarity and distance will vary. This endpoint currently records a `CHECK_IN` attendance event when all required checks pass.

## 10. Idempotency and expected failures

- Use a fresh UUID idempotency key for each new attendance attempt. Reuse the same key only to retry the exact same request after a network interruption.
- A previously stored key returns `409 Conflict` with `status: DUPLICATE` before face or GPS checks. The current repository lookup is by key alone, so use globally unique UUIDs.
- Face mismatch returns `400` with `status: REJECTED`, `faceMatch: false`, and reason `Identity mismatch`. This attempt is stored and consumes the key.
- A face match outside the geofence returns `400` with `status: REJECTED` and reason `OUTSIDE_GEOFENCE`. This attempt is stored and consumes the key.
- Liveness rejection returns `400` with `status: REJECTED`; it stops before embedding comparison and does not store an attendance event.
- Missing active face profile returns `404 EMPLOYEE_NOT_ENROLLED` for the employee resolved from the employee token.
- No office configured returns `500 NO_OFFICE_CONFIGURED`.
- Missing/invalid token returns `401`; an employee token calling an admin endpoint returns `403`.

## 11. Current local demo settings and interpretation

The Python service settings have been relaxed for development: blur cutoff `30`, liveness cutoff `0.1`, and match cutoff `0.5` by default. Check the Python verification log for the actual configured threshold; container environment variables can override these defaults. A `0.5` similarity cutoff is a provisional local test setting, not a probability or a validated real-world accuracy guarantee.

The demo texture liveness check is provisional and evaluates a single image. Do not treat it as a validated anti-spoofing or liveness system. Keep test images consented and local; do not commit them to Git.

## 12. Quick end-to-end checklist

- [ ] PostgreSQL is running and Java connects successfully.
- [ ] Python `GET /health` returns `UP`.
- [ ] Java `GET /api/v1/health` returns HTTP 200 with `status: UP` and `database: UP`.
- [ ] Admin login returns an `ADMIN` token.
- [ ] Employee creation returns an employee ID.
- [ ] Account provisioning returns an active `EMPLOYEE` account.
- [ ] Office coordinates/radius are configured.
- [ ] Admin face enrollment returns `status: ACTIVE`.
- [ ] Employee login returns an `EMPLOYEE` token.
- [ ] Attendance with a fresh key returns `status: VERIFIED`.
- [ ] A deliberate negative case returns a rejection and does not incorrectly return `VERIFIED`.
