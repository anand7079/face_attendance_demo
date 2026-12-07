# MASHCOD Face Attendance
## Milestone 2 – Domain Model, JPA Entities & Repositories

**Project:** MASHCOD Face Attendance  
**Milestone:** 2 of the backend-first implementation roadmap  
**Prerequisite:** Milestone 1 completed — Spring Boot application starts, Neon PostgreSQL connection works, Flyway migrations run, and the health endpoint is verified.  
**Implementation style:** Java 21, Spring Boot, Spring Data JPA, PostgreSQL, Flyway, Maven.  
**UI:** Not included. All verification is through application startup, database inspection, and Postman where an API exists.

---

## 1. Goal and completion criteria

In this milestone, create the Java persistence/domain layer that maps the database schema established in Milestone 1.

By the end:

- Every table in the agreed Milestone 1 schema has a corresponding JPA entity where appropriate.
- Entity-to-table, column, enum, relationship, and ID mappings match the actual Flyway SQL exactly.
- Spring Data repositories exist for the entities that need application-level access.
- Repository queries needed by later milestones are defined and tested.
- Hibernate schema generation is disabled; Flyway remains the only schema-change mechanism.
- The application starts cleanly against the local/test database and Neon.
- No authentication, employee-management API, attendance workflow, face matching, or UI is implemented yet.

**Important:** The existing Flyway migration files are the source of truth. Do not redesign the database or invent columns while writing entities. If the actual Milestone 1 schema differs from the suggested model below, follow the actual schema and record any required schema change as a new Flyway migration.

---

## 2. Scope

### Included

1. Review the Milestone 1 migrations and database schema.
2. Agree entity names, Java types, nullability, defaults, and relationships.
3. Implement JPA entities.
4. Implement Spring Data JPA repositories.
5. Add repository-level tests.
6. Verify mappings against PostgreSQL.
7. Document decisions and any schema mismatch.

### Explicitly excluded

- Login, JWT, password hashing, roles and authorization.
- Employee create/update/deactivate APIs.
- Office configuration APIs.
- Face enrollment or face verification.
- GPS/geofence validation.
- Check-in/check-out APIs.
- Reporting, CSV export, frontend and PWA.
- Multi-tenancy, billing, payroll, shifts and production-scale features.

These are later milestones. Keep this milestone focused on persistence.

---

## 3. First task: inspect the actual Milestone 1 database

Before creating Java classes:

1. Open the project and inspect all files under `src/main/resources/db/migration`.
2. Record each table, primary key, foreign key, unique constraint, index, nullable column, default and check constraint.
3. Connect to the same database used by the application and inspect the actual tables.
4. Compare the live schema with the migration scripts.
5. Resolve discrepancies before mapping entities.

Useful PostgreSQL inspection queries:

```sql
-- List tables in the public schema
SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'public'
  AND table_type = 'BASE TABLE'
ORDER BY table_name;

-- Inspect columns and database types
SELECT
    table_name,
    column_name,
    data_type,
    udt_name,
    is_nullable,
    column_default
FROM information_schema.columns
WHERE table_schema = 'public'
ORDER BY table_name, ordinal_position;

-- Inspect foreign-key constraints
SELECT
    tc.table_name,
    kcu.column_name,
    ccu.table_name AS referenced_table,
    ccu.column_name AS referenced_column,
    tc.constraint_name
FROM information_schema.table_constraints tc
JOIN information_schema.key_column_usage kcu
  ON tc.constraint_name = kcu.constraint_name
 AND tc.table_schema = kcu.table_schema
JOIN information_schema.constraint_column_usage ccu
  ON ccu.constraint_name = tc.constraint_name
 AND ccu.table_schema = tc.table_schema
WHERE tc.constraint_type = 'FOREIGN KEY'
  AND tc.table_schema = 'public'
ORDER BY tc.table_name, kcu.column_name;
```

Create a small mapping sheet before coding:

| Database table | Java entity | Primary key | Relationships |
|---|---|---|---|
| companies | Company | Match migration | Confirm from FK |
| users | UserAccount (or actual agreed name) | Match migration | Company, if present |
| employees | Employee | Match migration | Company/user, if present |
| offices | Office | Match migration | Company, if present |
| face_profiles | FaceProfile | Match migration | Employee |
| attendance_events | AttendanceEvent | Match migration | Employee/office |
| audit_logs | AuditLog | Match migration | Actor/user, if present |

The table names above are an expected domain inventory, not permission to create tables that are absent from the actual migrations. Add, omit or rename rows to match Milestone 1.

---

## 4. Suggested package structure

Adapt this to the package name and conventions already established in Milestone 1. Do not rename the root package just for this milestone.

```text
src/main/java/<your-base-package>/
├── MASHCODFaceAttendanceApplication.java
├── common/
│   └── persistence/
│       └── BaseAuditableEntity.java       # only if shared audit fields exist
├── company/
│   ├── entity/
│   │   └── Company.java
│   └── repository/
│       └── CompanyRepository.java
├── user/
│   ├── entity/
│   │   └── UserAccount.java
│   └── repository/
│       └── UserAccountRepository.java
├── employee/
│   ├── entity/
│   │   └── Employee.java
│   └── repository/
│       └── EmployeeRepository.java
├── office/
│   ├── entity/
│   │   └── Office.java
│   └── repository/
│       └── OfficeRepository.java
├── face/
│   ├── entity/
│   │   └── FaceProfile.java
│   └── repository/
│       └── FaceProfileRepository.java
├── attendance/
│   ├── entity/
│   │   └── AttendanceEvent.java
│   └── repository/
│       └── AttendanceEventRepository.java
└── audit/
    ├── entity/
    │   └── AuditLog.java
    └── repository/
        └── AuditLogRepository.java

src/test/java/<your-base-package>/
├── .../repository/
│   ├── CompanyRepositoryTest.java
│   ├── EmployeeRepositoryTest.java
│   ├── OfficeRepositoryTest.java
│   └── AttendanceEventRepositoryTest.java
└── ...
```

Use the actual entities and repositories required by the schema. Avoid creating empty packages/classes for future features.

---

## 5. Entity mapping rules

### 5.1 General rules

- Use `jakarta.persistence.*` annotations (Spring Boot 3+).
- Use explicit `@Table` and `@Column` names to match PostgreSQL exactly.
- Match Java types to database types deliberately.
- Match nullability with `nullable = false` only when the database column is `NOT NULL`.
- Match string lengths to the database column length.
- Use `BigDecimal` for decimal values; do not use `double` for money or exact decimal data.
- Use `UUID` only if the database primary/foreign key is actually UUID.
- Use `Long` only if the database key is actually `BIGINT`/identity.
- Use `Instant` for UTC instants or `OffsetDateTime` where the schema/application explicitly preserves an offset. Match the PostgreSQL timestamp type.
- Use `LocalDate` for date-only values.
- Do not add Lombok unless it is already part of the project convention and its use is safe for JPA entities.
- Do not expose entities directly from future REST controllers; DTOs will be introduced in the API milestones.

### 5.2 Primary keys

Use the strategy that matches the migration.

Examples only:

```java
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;
```

or, for a database-generated UUID strategy already defined in SQL:

```java
@Id
@GeneratedValue
private UUID id;
```

Do not change the database's ID strategy to make the Java code easier.

### 5.3 Relationships

- Add `@ManyToOne` / `@OneToOne` only where a real foreign key exists.
- Prefer unidirectional relationships unless a bidirectional association is genuinely needed.
- Set `fetch = FetchType.LAZY` for `@ManyToOne` and `@OneToOne` unless there is a documented reason otherwise.
- Do not cascade deletes from a company or employee into attendance history unless the product's retention and deletion rules explicitly require it.
- Avoid `CascadeType.ALL` by default.
- Avoid `@Data` on entities because generated `equals`, `hashCode` and `toString` can traverse lazy relationships or cause recursion.
- Do not use `FetchType.EAGER` as a shortcut to fix serialization or query issues.

### 5.4 Enums

If the schema stores readable enum values, use:

```java
@Enumerated(EnumType.STRING)
@Column(name = "status", nullable = false)
private EmployeeStatus status;
```

The enum constants must match the persisted values exactly. Never use `EnumType.ORDINAL` for business statuses.

If the schema uses a PostgreSQL native enum, verify the Hibernate mapping strategy against the project's Hibernate version. Do not assume a normal VARCHAR enum mapping will work with a native PostgreSQL enum.

### 5.5 Audit fields

Only introduce a shared base entity if multiple tables really have the same audit columns and semantics.

For example, if the database has `created_at` and `updated_at` columns, choose one consistent strategy:
- Hibernate `@CreationTimestamp` / `@UpdateTimestamp`, or
- Spring Data JPA auditing with `@CreatedDate` / `@LastModifiedDate`.

Do not combine multiple mechanisms for the same column. Confirm whether the database has defaults/triggers and decide which layer owns timestamp population. Test the chosen behavior against PostgreSQL.

---

## 6. Entity inventory and domain responsibilities

The following describes likely responsibilities. Exact fields must be taken from the actual migration scripts.

### Company

Represents the demo organization/tenant boundary. In this first demo there may be one company, but keep relationships consistent with the schema so the model does not assume global employees if company ownership is stored.

### UserAccount

Represents an application login identity, if the schema separates login accounts from employee records. Keep authentication-specific behavior out of this milestone. Do not store raw passwords or invent password fields; map only columns that already exist.

### Employee

Represents a person whose attendance is recorded. Employee identity and login identity may be separate concepts. Follow the schema's FK design and do not assume one-to-one unless enforced by a unique constraint.

### Office

Represents the office/site whose coordinates and permitted radius will later be used for geofence validation. Map coordinates and radius using the exact database types and units from the migration. Do not implement distance calculations here.

### FaceProfile

Represents stored face-enrollment metadata or an embedding reference, depending on the schema. Treat biometric data as sensitive. Do not log embedding contents, return them in API responses, or create sample real-person biometric data for tests. Keep any storage/retention fields aligned with the schema.

### AttendanceEvent

Represents an attendance event or check-in/check-out record according to the schema. Preserve the event's server timestamp, employee and office references, verification outcomes, and idempotency fields only if those columns exist. Business validation and duplicate prevention belong to the attendance service milestone, not entity setters.

### AuditLog

Represents a record of important administrative/system actions if the schema includes it. Avoid storing passwords, tokens, face embeddings, or unnecessary personal data in audit details.

---

## 7. Repository implementation

Extend `JpaRepository<Entity, IdType>` for standard persistence.

Example pattern — adjust class names and ID type to the actual schema:

```java
public interface EmployeeRepository
        extends JpaRepository<Employee, UUID> {

    boolean existsByCompanyIdAndEmployeeCode(
            UUID companyId,
            String employeeCode
    );
}
```

The example assumes `companyId`, `employeeCode`, and UUID identifiers exist. Do not copy it unchanged if the actual entity uses different field names or types.

Repository query guidelines:

- Prefer derived query methods for simple lookups.
- Use `@Query` only when the query is not clear or practical as a derived method.
- Use named parameters for JPQL.
- Use native SQL only when PostgreSQL-specific behavior is needed and document why.
- Do not add speculative methods for every possible future report.
- Add pagination to list queries that could grow.
- For existence checks, use `existsBy...` rather than loading an entire entity.
- Add indexes through Flyway migrations, never through Hibernate schema generation.

Potential repository needs, subject to actual schema:

| Repository | Candidate query | Later use |
|---|---|---|
| CompanyRepository | Find active company by ID | Company context |
| UserAccountRepository | Find account by normalized login identifier | Authentication |
| EmployeeRepository | Find employee by company and employee code | Employee management |
| EmployeeRepository | List active employees by company, paginated | Admin listing |
| OfficeRepository | List active offices by company | Office configuration |
| FaceProfileRepository | Find active profile by employee | Face verification |
| AttendanceEventRepository | Find events by employee and date range, paginated | Attendance/reporting |
| AuditLogRepository | Find audit events by date range, paginated | Audit review |

Only implement methods supported by the actual field names and expected upcoming use cases.

---

## 8. JPA and Flyway configuration

Use the configuration already proven in Milestone 1 and compare it with `D:\workstation\restaurant_demo` if that project is available to the developer. Do not replace working settings merely to follow a generic example.

The key invariant is:

**Flyway owns schema creation and changes. Hibernate validates mappings; it does not create or update tables.**

Typical configuration intent:

```properties
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.open-in-view=false
```

Retain the existing Flyway enablement and migration location from Milestone 1. Avoid setting `ddl-auto=create`, `create-drop`, or `update` in any shared/test/deployment configuration.

If Hibernate validation fails:
1. Read the exact table/column/type named in the error.
2. Compare the entity annotation with the Flyway SQL.
3. Decide whether the Java mapping is wrong or a schema change is genuinely needed.
4. If the database needs to change, add a new forward-only Flyway migration.
5. Never edit an already-applied migration in a shared database.

---

## 9. Testing strategy

### 9.1 Repository tests

Use the actual test setup already selected in Milestone 1. Prefer testing against PostgreSQL-compatible behavior. If using Testcontainers is not possible in the current environment, use a dedicated test database with the same PostgreSQL major version and run Flyway migrations there.

Do not use H2 as the only proof of correctness when production is PostgreSQL; differences in UUIDs, enums, JSON, indexes, timestamp types and SQL behavior can hide problems.

Tests should cover:

- Save and retrieve a representative entity.
- Verify nullable and non-nullable fields.
- Verify unique constraints (database constraint is authoritative).
- Verify foreign-key relationships.
- Verify repository finder methods.
- Verify pagination and sorting where implemented.
- Verify enum persistence if enums exist.
- Verify timestamp persistence and timezone behavior.
- Verify that Flyway runs before Hibernate validation.

### 9.2 Suggested test pattern

```java
@DataJpaTest
class EmployeeRepositoryTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Test
    void repositoryContextLoads() {
        assertThat(employeeRepository).isNotNull();
    }
}
```

This is only a skeleton. Add valid fixtures using the required parent records and actual schema constraints. Configure the test profile so it uses the intended PostgreSQL test database and Flyway migrations.

### 9.3 Manual verification

1. Start the application locally.
2. Confirm Flyway reports no pending migration errors.
3. Confirm Hibernate validation succeeds.
4. Run repository tests.
5. Start the deployed service and confirm it still starts against Neon.
6. Recheck the Milestone 1 health endpoint.
7. Confirm no unexpected DDL was executed by Hibernate.

---

## 10. Implementation sequence

Complete the work in this order. Do not start the next item until the previous one passes.

### Step 1 — Schema inventory
- Read every Milestone 1 migration.
- Inspect the actual Neon schema.
- Produce the entity/table/column mapping sheet.
- Resolve mismatches.

**Exit check:** Every entity field can be traced to a real database column.

### Step 2 — Common persistence conventions
- Confirm package naming.
- Confirm ID types and generation strategies.
- Confirm timestamp strategy.
- Confirm enum strategy.
- Confirm JPA/Flyway settings.

**Exit check:** A short, agreed set of mapping conventions exists.

### Step 3 — Core entities
- Implement Company, UserAccount, Employee and Office only if present in the schema.
- Add exact relationships and constraints.
- Start the application after each logical group.

**Exit check:** Hibernate validation passes for these mappings.

### Step 4 — Supporting entities
- Implement FaceProfile, AttendanceEvent and AuditLog only if present in the schema.
- Apply the same mapping rules.
- Avoid exposing biometric or audit-sensitive fields.

**Exit check:** All entity mappings validate.

### Step 5 — Repositories
- Add repositories for the entities needed by upcoming milestones.
- Add only grounded query methods.
- Compile and run repository tests.

**Exit check:** All repository interfaces start and their tests pass.

### Step 6 — Database integration verification
- Run all tests against PostgreSQL.
- Verify unique/FK constraints and pagination.
- Confirm Flyway remains the schema owner.
- Confirm the health endpoint remains functional.

**Exit check:** Local and deployed applications start without schema or mapping errors.

### Step 7 — Handover
Record:
- Final entity and repository list.
- Any schema differences discovered.
- New Flyway migration filenames, if any.
- Test commands and outcomes.
- Known limitations and decisions for Milestone 3.

---

## 11. Useful commands

Run from the Spring Boot project root.

```bash
# Compile
mvn clean compile

# Run unit and repository tests
mvn test

# Package
mvn clean package

# Run locally (if the project uses Spring Boot Maven plugin)
mvn spring-boot:run
```

If the project uses Maven Wrapper, prefer:

```bash
./mvnw clean compile
./mvnw test
./mvnw clean package
```

On Windows Command Prompt or PowerShell, use `mvnw.cmd` where appropriate.

---

## 12. Definition of done

Milestone 2 is complete only when all applicable items are true:

- [ ] Actual Milestone 1 migration scripts and Neon schema have been reviewed.
- [ ] Entity/table/column mapping sheet is complete.
- [ ] Every entity matches the actual schema.
- [ ] Relationships match actual foreign keys and uniqueness constraints.
- [ ] Repositories compile and start successfully.
- [ ] Repository tests pass against PostgreSQL-compatible infrastructure.
- [ ] Flyway runs successfully.
- [ ] Hibernate `ddl-auto=validate` succeeds.
- [ ] Hibernate is not creating/updating the schema.
- [ ] Existing health endpoint still works locally and on Render.
- [ ] No biometric data, passwords, tokens or secrets are written to logs.
- [ ] Handover notes for Milestone 3 are recorded.

---

## 13. What comes next — Milestone 3

After this milestone, implement **authentication and authorization**:

- Admin and employee login flows based on the agreed account model.
- Password hashing (e.g. BCrypt or Argon2, selected deliberately).
- JWT access-token generation and validation.
- Spring Security filter chain.
- Role/authority checks for admin and employee endpoints.
- Authentication tests and Postman requests.
- Secure configuration of JWT secrets through environment variables.

Do not implement authentication as part of Milestone 2. The repository and entity layer should be stable first.

---

## 14. Important implementation handoff

At the beginning of implementation, share or inspect:
- The Milestone 1 Flyway migration files.
- `pom.xml`.
- `application.properties` / `application.yml` and profile-specific config, with secrets removed.
- Existing package structure.
- The relevant JPA/Flyway configuration from `D:\workstation\restaurant_demo`, if you want the new project to follow the same conventions.

Never include database passwords, JWT secrets, API keys, or real employee biometric data in shared files or screenshots.

**Working rule:** implement one step, run its checks, fix errors, and only then proceed. Keep the project backend-only until the attendance APIs are working end-to-end.
