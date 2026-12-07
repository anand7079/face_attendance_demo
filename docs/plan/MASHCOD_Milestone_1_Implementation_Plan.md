# MASHCOD Face Attendance — Milestone 1 Implementation Plan

**Version:** 1.0 | **Date:** 7 December 2026

## 1. Objective

Build and verify the backend foundation before starting authentication, attendance workflows, face verification, or the React UI.

Milestone 1 must deliver:
- Java 21 / Spring Boot Maven application.
- Neon PostgreSQL connectivity using environment variables.
- Flyway-managed schema migrations.
- Spring Data JPA / Hibernate mappings with schema validation.
- `GET /api/v1/health` that checks both application and database availability.
- Local Postman tests and a Render deployment connected to Neon.

**Out of scope:** JWT/security implementation, employee CRUD, face recognition, GPS validation, check-in/out, reports, React UI, payroll, shifts, billing, and multi-tenancy features beyond the agreed demo foundation.

## 2. Reference project: `D:\workstation\restaurant_demo`

The new project's Flyway and JPA conventions should be compared with this existing project before writing final configuration.

**Access limitation:** I cannot directly inspect a Windows `D:\` path from this chat. To align the implementation precisely, upload or paste these files when we begin:
1. `pom.xml`
2. `src/main/resources/application.properties` or `application.yml`
3. The Flyway migration directory and SQL files
4. One representative JPA entity and repository
5. Any custom datasource/JPA/Flyway configuration class

We will reuse suitable technical conventions, not restaurant-specific tables or business logic. In particular, compare dependency versions, datasource property names, migration naming/location, Hibernate DDL mode, ID strategy, timestamp handling, and repository style.

## 3. Technology baseline

| Area | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.x, stable compatible release |
| Build | Maven |
| ORM | Spring Data JPA + Hibernate |
| Database | Neon PostgreSQL |
| Migrations | Flyway |
| API | Spring Web / REST |
| Validation | Jakarta Bean Validation |
| Health | Spring Boot Actuator plus a minimal application endpoint |
| API testing | Postman |
| Cloud | Render |

Use Spring Boot's dependency-management BOM. Avoid independently pinning Hibernate, Spring Framework, Flyway, or PostgreSQL driver versions unless compatibility requires it.

## 4. Generate the project

Suggested project details:
- Group: `com.mashcod`
- Artifact: `face-attendance`
- Name: `MASHCOD Face Attendance`
- Packaging: Jar
- Java: 21

Spring Initializr dependencies:
- Spring Web
- Spring Data JPA
- PostgreSQL Driver
- Flyway Migration
- Validation
- Spring Boot Actuator
- Lombok only if it matches the coding style used in `restaurant_demo`

Depending on the selected Spring Boot / Flyway version, PostgreSQL support may require the separate `org.flywaydb:flyway-database-postgresql` module. Verify the generated dependency set and compatible version rather than guessing.

Do not add Spring Security, JWT, Redis, Kafka, MapStruct, OpenAPI, or face-recognition dependencies in this milestone.

## 5. Proposed project structure

```text
src/main/java/com/mashcod/attendance/
  FaceAttendanceApplication.java
  config/
  common/
    exception/
    response/
  health/
    HealthController.java
    HealthService.java
  persistence/
    entity/

src/main/resources/
  application.yml
  db/migration/
    V1__create_core_tables.sql
    V2__add_initial_indexes.sql
```

Adjust package names to match the established conventions in `restaurant_demo` where sensible.

## 6. Neon database preparation

1. Create/select a dedicated Neon database for this demo.
2. Prefer a dedicated application database role with only the permissions the service needs.
3. Copy the exact connection details from Neon.
4. Use the appropriate pooled connection endpoint for the running application if recommended by Neon; keep a direct endpoint available for administrative/migration use if needed.
5. Enable SSL as required by Neon.
6. Never commit the connection URL, username, or password.

JDBC URL shape (illustrative only):

```text
jdbc:postgresql://HOST/DB_NAME?sslmode=require
```

Use the exact host and options supplied by Neon.

## 7. Environment variable contract

Use consistent names locally and on Render:

| Variable | Purpose |
|---|---|
| `DB_URL` | PostgreSQL JDBC URL |
| `DB_USERNAME` | Neon application role |
| `DB_PASSWORD` | Database password |
| `SPRING_PROFILES_ACTIVE` | `local` locally, `prod` on Render |
| `PORT` | Render-provided HTTP port |
| `APP_TIME_ZONE` | `Asia/Kolkata` |

For the first iteration, set variables in IntelliJ Run Configuration. A `.env` file is not automatically loaded by every Spring Boot setup. Add secret files to `.gitignore`; never put real credentials in `application.yml`.

## 8. Flyway and JPA configuration rules

The exact property syntax/layout will be matched to `restaurant_demo` after its files are shared. The required behaviour is:

### Datasource
- PostgreSQL JDBC driver.
- URL, username, and password supplied through environment variables.
- Neon SSL settings retained.
- Modest connection-pool sizing for this small demo.

### Flyway
- Enabled.
- Migration location: `classpath:db/migration`.
- Flyway runs before Hibernate validation.
- For a brand-new empty schema, keep baseline-on-migrate disabled.
- Never edit a versioned migration after it has been applied to a shared database; create a new migration instead.
- Use PostgreSQL-compatible SQL.

### JPA / Hibernate
- `spring.jpa.hibernate.ddl-auto=validate`
- Never use `create`, `create-drop`, or `update`.
- Let Hibernate validate mappings against the schema created by Flyway.
- Use consistent timestamp handling; store real event instants as timezone-aware timestamps (`TIMESTAMPTZ`).
- Keep SQL logging off in the cloud profile; enable only when debugging locally.

**Non-negotiable rule:** Flyway owns schema creation and evolution. Hibernate maps and validates; it does not modify the schema.

## 9. Initial schema scope

The initial migration set should create the minimum tables needed for the demo's agreed domain:

| Table | Purpose | Initial fields to consider |
|---|---|---|
| `companies` | Demo company | id, name, status, created_at, updated_at |
| `app_users` | Admin/employee login identity foundation | id, company_id, email, password_hash, role, status, created_at, updated_at |
| `employees` | Employee profile | id, company_id, user_id, employee_code, full_name, status, created_at, updated_at |
| `offices` | Geofence configuration | id, company_id, name, latitude, longitude, radius_meters, max_gps_accuracy_meters, status, created_at, updated_at |
| `face_profiles` | Enrolled biometric template reference | id, employee_id, encrypted_template/reference, model_version, consent_recorded_at, created_at, updated_at |
| `attendance_events` | Check-in/out record | id, company_id, employee_id, office_id, event_type, event_time, latitude, longitude, gps_accuracy_meters, verification_status, idempotency_key, created_at |
| `audit_logs` | Important admin/security actions | id, company_id, actor_user_id, action, entity_type, entity_id, details, created_at |

Before writing V1 SQL, settle:
- One consistent primary-key strategy (UUID is a reasonable choice for externally exposed identifiers).
- Whether `employees.user_id` may initially be nullable.
- Unique constraints for company + email and company + employee_code.
- One active face profile per employee.
- Latitude/longitude bounds and positive radius/accuracy checks.
- `TIMESTAMPTZ` for event instants.
- `JSONB` for structured audit details if needed.
- Foreign-key deletion behaviour; do not cascade-delete attendance history by default.
- Indexes for company, employee, and date-based attendance queries.

Do not store raw face photographs by default. Later biometric implementation should prefer encrypted templates, strict access controls, consent, retention/deletion rules, and a manual alternative. Do not collect real employee biometric data during Milestone 1.

The actual SQL files will be supplied and reviewed during implementation; this plan intentionally defines scope rather than pretending migrations have already been tested.

## 10. Health endpoint

Implement:

`GET /api/v1/health`

Successful response example:

```json
{
  "status": "UP",
  "application": "mashcod-face-attendance",
  "database": "UP"
}
```

Requirements:
- Check the database with a lightweight query.
- Return HTTP 200 when the application and database are available.
- Return HTTP 503 when the database is unavailable.
- Never expose JDBC credentials, SQL, stack traces, or internal infrastructure details.
- Log technical exceptions server-side.
- Do not expose sensitive Actuator endpoints publicly. Actuator may support internal health checks, while the application endpoint returns only the safe fields above.

## 11. Implementation sequence and acceptance criteria

### Step 1 — Inspect `restaurant_demo`
Review its Maven dependencies, Java/Spring Boot versions, datasource configuration, Flyway setup/migrations, Hibernate DDL setting, entity ID strategy, timestamp mapping, and repository conventions.

**Deliverable:** brief comparison showing what we will reuse and what we will change.

### Step 2 — Generate the new project
Generate the Maven project, open it in IntelliJ, verify Maven import, run the empty app, and commit the skeleton.

**Pass when:** `mvn clean test` succeeds and the app starts.

### Step 3 — Connect to Neon
Configure IntelliJ environment variables and datasource properties. Verify connectivity before adding entities.

**Pass when:** the app connects to the intended Neon database without secrets in source control.

### Step 4 — Configure Flyway
Add/verify compatible Flyway dependencies, configure the migration location, create reviewed SQL migrations, start the app, and inspect logs and Neon schema history.

**Pass when:** migrations apply successfully to an empty schema and their versions appear in Flyway history.

### Step 5 — Add JPA mappings
Add entity mappings for the initial tables and repositories only where required. Set Hibernate DDL mode to `validate`.

**Pass when:** application startup validates the schema without Hibernate creating or updating tables.

### Step 6 — Implement health API
Add controller/service and safe handling for database failure.

**Pass when:** Postman receives the expected status and JSON response for both connected and unavailable database scenarios.

### Step 7 — Postman verification
Create a collection named `MASHCOD Face Attendance — Milestone 1` with:
1. `GET {{baseUrl}}/api/v1/health` — expect 200 when DB is available.
2. The same request with DB unavailable in a controlled local test — expect 503 and no secret leakage.

Also verify in Neon:
- Flyway history table exists.
- Expected tables, foreign keys, unique constraints, checks, and indexes exist.
- No unintended schema objects were created by Hibernate.

### Step 8 — Deploy to Render
Push the repository, create a Render Web Service, configure build/start commands for the generated project, set environment variables in Render, ensure the server listens on Render's `PORT`, deploy, inspect logs, and test the deployed endpoint through Postman.

**Pass when:** Render starts, Flyway completes, Hibernate validates, and the deployed health endpoint reports database UP.

## 12. Postman test matrix

| Test | Expected result |
|---|---|
| Maven clean build | Success |
| Local application startup | Success |
| Neon connection | Successful |
| Flyway first run on empty schema | Migrations apply |
| Restart against same schema | No duplicate migration execution |
| Hibernate validation | No schema mismatch |
| Health with DB available | HTTP 200; database UP |
| Health with DB unavailable | HTTP 503; safe response |
| Repository secret check | No credentials committed |
| Render deployment | Service starts and health test passes |

## 13. Troubleshooting guide

**Maven dependency/certificate errors**
- Verify IntelliJ project SDK and Maven JDK are Java 21.
- Check corporate proxy/certificate configuration if Maven cannot download dependencies.
- After fixing the underlying issue, retry `mvn -U clean verify`.
- IntelliJ's green Run button succeeding does not prove Maven dependency resolution is healthy.

**Neon connection errors**
- Verify host, database, role, password, SSL mode, and pooled/direct endpoint.
- Keep username/password in separate datasource properties to avoid URL-encoding mistakes.
- Check network access and connection limits.
- Never paste secrets into logs or chat.

**Flyway migration errors**
- Identify the first failing SQL statement.
- Inspect Flyway schema history.
- Fix an unapplied migration before retrying.
- If a migration has already succeeded in a shared environment, add a new migration.
- Do not casually delete Flyway history or manually mark a migration successful.

**Hibernate validation errors**
- Compare table/column names, SQL types, nullability, lengths, UUID strategy, and timestamp mappings.
- Fix the mapping or migration deliberately.
- Do not switch `ddl-auto` to `update` as a workaround.

**Render deployment errors**
- Check build logs, Java runtime, start command, environment variables, port binding, and DB connectivity.
- A free Render service may sleep when idle, making its first request slower. Check logs before treating a cold start as an application defect.

## 14. Security baseline

- Store secrets only in environment variables or an appropriate secret store.
- Do not commit `.env` files.
- Do not expose Actuator environment/configuration endpoints.
- Return safe error responses; keep technical detail in server logs.
- Use a restricted database role.
- Do not collect real biometric data in this milestone.
- Later biometric enrollment requires informed consent, purpose limitation, retention/deletion, encryption, restricted access, and a non-biometric/manual alternative.
- Avoid unnecessary logging of GPS and biometric data.

## 15. Milestone deliverables

At completion, the repository must contain:
- Java 21 Spring Boot Maven project.
- Agreed package structure.
- Externalized Neon datasource configuration.
- Flyway configuration and reviewed SQL migration files.
- JPA mappings with Hibernate `validate`.
- Initial schema in Neon.
- Health controller/service endpoint.
- Safe database failure response.
- Postman collection and environment without secrets.
- README with local run, migration, test, and deployment instructions.
- Successful Render deployment connected to Neon.
- Configuration comparison against `D:\workstation\restaurant_demo`.

## 16. Definition of done

- [ ] Maven build succeeds.
- [ ] Application starts locally.
- [ ] Neon connection works using environment variables.
- [ ] Flyway applies migrations on a clean schema.
- [ ] Restart does not reapply completed migrations.
- [ ] Expected tables, constraints, and indexes exist in Neon.
- [ ] JPA mappings match the schema.
- [ ] Hibernate is configured with `validate`.
- [ ] Health endpoint returns 200 / database UP when connected.
- [ ] Health endpoint returns safe 503 when DB is unavailable.
- [ ] Postman tests pass.
- [ ] No secrets are committed.
- [ ] Render deployment passes the health test.
- [ ] Flyway/JPA configuration has been compared with `D:\workstation\restaurant_demo`.

## 17. Next milestone

After Milestone 1 passes, proceed to Milestone 2: refine domain entities and repositories, then Milestone 3: authentication and authorization.

**Working method:** implement one step at a time. For each step, provide exact file paths, complete file contents, commands, expected logs/results, and Postman checks. Do not advance until the current acceptance criteria pass.
