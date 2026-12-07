CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE companies
(
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(150) NOT NULL,
    code        VARCHAR(40) NOT NULL UNIQUE,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE app_users
(
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id     UUID NOT NULL REFERENCES companies(id),
    email          VARCHAR(180) NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,
    role           VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'EMPLOYEE')),
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    last_login_at  TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_app_users_company_email UNIQUE (company_id, email)
);

CREATE TABLE employees
(
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id     UUID NOT NULL REFERENCES companies(id),
    user_id        UUID UNIQUE REFERENCES app_users(id),
    employee_code  VARCHAR(40) NOT NULL,
    full_name      VARCHAR(150) NOT NULL,
    department     VARCHAR(100),
    designation    VARCHAR(100),
    joining_date   DATE,
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_employees_company_code UNIQUE (company_id, employee_code)
);

CREATE TABLE offices
(
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id             UUID NOT NULL REFERENCES companies(id),
    office_name            VARCHAR(120) NOT NULL,
    latitude               NUMERIC(10,7) NOT NULL CHECK (latitude >= -90 AND latitude <= 90),
    longitude              NUMERIC(10,7) NOT NULL CHECK (longitude >= -180 AND longitude <= 180),
    allowed_radius_meters  INTEGER NOT NULL CHECK (allowed_radius_meters > 0),
    max_gps_accuracy_meters INTEGER NOT NULL CHECK (max_gps_accuracy_meters > 0),
    timezone               VARCHAR(60) NOT NULL DEFAULT 'Asia/Kolkata',
    active                 BOOLEAN NOT NULL DEFAULT TRUE,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE face_profiles
(
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id              UUID NOT NULL REFERENCES companies(id),
    employee_id             UUID NOT NULL REFERENCES employees(id) UNIQUE,
    model_name              VARCHAR(100) NOT NULL,
    model_version           VARCHAR(80) NOT NULL,
    embedding_ciphertext    TEXT,
    encryption_key_version  VARCHAR(40) NOT NULL,
    status                  VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    enrolled_at             TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE attendance_events
(
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id                 UUID NOT NULL REFERENCES companies(id),
    employee_id                UUID NOT NULL REFERENCES employees(id),
    office_id                  UUID REFERENCES offices(id),
    event_type                 VARCHAR(20) NOT NULL CHECK (event_type IN ('CHECK_IN', 'CHECK_OUT')),
    event_time                 TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    latitude                   NUMERIC(10,7),
    longitude                  NUMERIC(10,7),
    gps_accuracy_meters        NUMERIC(8,2),
    distance_from_office_meters NUMERIC(10,2),
    face_match                 BOOLEAN NOT NULL,
    face_match_score           NUMERIC(8,5),
    verification_reference     VARCHAR(100),
    idempotency_key            VARCHAR(100) NOT NULL,
    source                     VARCHAR(20) NOT NULL DEFAULT 'MOBILE_WEB',
    created_at                 TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_attendance_events_idempotency UNIQUE (company_id, employee_id, idempotency_key)
);

CREATE TABLE audit_logs
(
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id   UUID NOT NULL REFERENCES companies(id),
    actor_user_id UUID REFERENCES app_users(id),
    action       VARCHAR(80) NOT NULL,
    entity_type  VARCHAR(60) NOT NULL,
    entity_id    UUID,
    reason       VARCHAR(500),
    metadata     JSONB,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
