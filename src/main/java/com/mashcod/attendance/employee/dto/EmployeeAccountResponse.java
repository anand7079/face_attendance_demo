package com.mashcod.attendance.employee.dto;

import java.util.UUID;

public record EmployeeAccountResponse(
        UUID accountId,
        UUID employeeId,
        String email,
        String role,
        String status
) {}
