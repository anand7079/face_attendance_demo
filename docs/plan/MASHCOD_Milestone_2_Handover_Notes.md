# Milestone 2 — Handover Notes

## Summary
Milestone 2 (Domain Model, JPA Entities & Repositories) is complete. All entities map to the Milestone 1 Flyway schema exactly. Hibernate `validate` passes. All repository tests pass against the real PostgreSQL database (`face_attendance_demo`).

## Entity / Table Mapping Sheet

| Database Table | Java Entity | Package | Primary Key | Relationships |
|---|---|---|---|---|
| `companies` | `Company` | `persistence.entity` | `UUID id` (`gen_random_uuid()`) | — |
| `app_users` | `AppUser` | `persistence.entity` | `UUID id` | `company_id` → companies |
| `employees` | `Employee` | `persistence.entity` | `UUID id` | `company_id` → companies, `user_id` → app_users |
| `offices` | `Office` | `persistence.entity` | `UUID id` | `company_id` → companies |
| `face_profiles` | `FaceProfile` | `persistence.entity` | `UUID id` | `employee_id` → employees |
| `attendance_events` | `AttendanceEvent` | `persistence.entity` | `UUID id` | `company_id` → companies, `employee_id` → employees, `office_id` → offices |
| `audit_logs` | `AuditLog` | `persistence.entity` | `UUID id` | `company_id` → companies, `actor_user_id` → app_users |

## Repositories

| Repository | Package | Custom Query Methods |
|---|---|---|
| `CompanyRepository` | `persistence.repository` | `findByCode`, `findAll(Pageable)` |
| `AppUserRepository` | `persistence.repository` | `findByEmail`, `findByCompanyIdAndEmail`, `findByCompanyId(Pageable)` |
| `EmployeeRepository` | `persistence.repository` | `findByEmployeeCode`, `findByCompanyIdAndEmployeeCode`, `findByUserId`, `findByCompanyId(Pageable)`, `countByCompanyIdAndStatus` |
| `OfficeRepository` | `persistence.repository` | `findByCompanyIdAndActiveTrue`, `findByCompanyId(Pageable)` |
| `FaceProfileRepository` | `persistence.repository` | `findByEmployeeId`, `findByEmployeeIdAndStatus` |
| `AttendanceEventRepository` | `persistence.repository` | `findByIdempotencyKey`, `findByCompanyId(Pageable)`, `findByCompanyIdAndEmployeeIdOrderByEventTimeDesc(Pageable)` |
| `AuditLogRepository` | `persistence.repository` | `findByCompanyId(Pageable)` |

## Mapping Conventions Used

- **ID strategy:** `@GeneratedValue(strategy = GenerationType.UUID)` matching `gen_random_uuid()` in SQL
- **Timestamps:** `OffsetDateTime` for `TIMESTAMPTZ` columns; `insertable = false, updatable = false` on `created_at`/`updated_at` so DB defaults (`CURRENT_TIMESTAMP`) own population
- **Decimals:** `BigDecimal` for `NUMERIC` columns (latitude, longitude, radius, scores, etc.)
- **Nullability:** `nullable = false` only where the DB column is `NOT NULL`
- **Unique constraints:** `@UniqueConstraint` on `(company_id, email)`, `(company_id, employee_code)`, `(company_id, employee_id, idempotency_key)` matching SQL
- **Check constraints:** Mapped as `VARCHAR` columns with Java-side validation; DB check constraints enforced by Flyway SQL
- **Enums:** Not used — status/role/event_type stored as `VARCHAR` with DB check constraints; Java uses `String`
- **Relationships:** None declared as JPA `@ManyToOne`/`@OneToOne` — FKs are tracked via raw UUID fields only, keeping entities unidirectional and simple (per Milestone 2 guidance to avoid speculative relationships)
- **Cascades:** None — no `CascadeType.ALL`; attendance history is not cascade-deleted

## Configuration

- `spring.jpa.hibernate.ddl-auto=validate` (Hibernate validates, does not create/update)
- `spring.flyway.enabled=true`, locations `classpath:db/migration`, `baseline-on-migrate=false`
- Flyway owns all schema changes; Hibernate does not issue DDL
- Datasource via env vars `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` with `postgres`/`postgres` defaults

## Test Results

- **Tests run:** 16, **Failures:** 0, **Errors:** 0
- Test classes: `CompanyRepositoryTest`, `EmployeeRepositoryTest`, `OfficeRepositoryTest`, `AttendanceEventRepositoryTest`
- All tests run against real PostgreSQL 16.16 on `face_attendance_demo`
- Flyway applies V1 + V2 on clean schema; on re-run, "Schema is up to date. No migration necessary"
- Hibernate validation passes with no schema mismatch

## Schema Differences from Reference Plan

None — the actual Flyway migrations (V1, V2) were used as the source of truth. Entities match the migrations exactly.

## No New Flyway Migrations

No new migrations were added. V1 and V2 from Milestone 1 are sufficient.

## Known Limitations / Decisions for Milestone 3

- Password hashing not yet implemented (Milestone 3 will add BCrypt/Argon2)
- No `@ManyToOne`/`@OneToOne` JPA relationships — FKs are plain UUID fields. Milestone 3 may add relationships if needed for auth queries.
- No shared base entity for audit fields — each entity declares `created_at`/`updated_at` individually with DB defaults
- `spring.jpa.open-in-view` is enabled by default (warning only); consider disabling for production
- Swagger/OpenAPI added (`/api/v1/swagger-ui.html`, `/api/v1/api-docs`) — only `/api/v1/health` is currently documented

## Next Steps — Milestone 3

Authentication and authorization:
- Admin and employee login flows
- Password hashing (BCrypt/Argon2)
- JWT access-token generation and validation
- Spring Security filter chain
- Role/authority checks
