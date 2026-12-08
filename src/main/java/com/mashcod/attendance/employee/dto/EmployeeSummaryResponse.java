package com.mashcod.attendance.employee.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public class EmployeeSummaryResponse {

    private UUID id;
    private String employeeCode;
    private String fullName;
    private String status;
    private boolean active;
    private OffsetDateTime updatedAt;

    public EmployeeSummaryResponse() {
    }

    public EmployeeSummaryResponse(UUID id, String employeeCode, String fullName,
                                   String status, OffsetDateTime updatedAt) {
        this.id = id;
        this.employeeCode = employeeCode;
        this.fullName = fullName;
        this.status = status;
        this.active = "ACTIVE".equals(status);
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
