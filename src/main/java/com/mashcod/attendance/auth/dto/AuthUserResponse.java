package com.mashcod.attendance.auth.dto;

import java.util.UUID;

public class AuthUserResponse {

    private UUID id;
    private String email;
    private String role;
    private String companyId;

    public AuthUserResponse() {
    }

    public AuthUserResponse(UUID id, String email, String role, String companyId) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.companyId = companyId;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getCompanyId() {
        return companyId;
    }

    public void setCompanyId(String companyId) {
        this.companyId = companyId;
    }
}
