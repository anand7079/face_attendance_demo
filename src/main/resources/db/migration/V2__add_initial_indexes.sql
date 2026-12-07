CREATE INDEX idx_app_users_company_id ON app_users (company_id);
CREATE INDEX idx_employees_company_id ON employees (company_id);
CREATE INDEX idx_offices_company_id ON offices (company_id);
CREATE INDEX idx_face_profiles_employee_id ON face_profiles (employee_id);
CREATE INDEX idx_attendance_events_company_employee_time ON attendance_events (company_id, employee_id, event_time DESC);
CREATE INDEX idx_attendance_events_company_time ON attendance_events (company_id, event_time DESC);
CREATE INDEX idx_attendance_events_idempotency_key ON attendance_events (idempotency_key);
CREATE INDEX idx_audit_logs_company_id ON audit_logs (company_id);
