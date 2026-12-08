package com.mashcod.attendance.face.exception;

import java.util.UUID;

public class EmployeeNotEnrolledException extends FaceServiceException {

    public EmployeeNotEnrolledException(UUID employeeId) {
        super("Employee is not enrolled for face verification: " + employeeId, "EMPLOYEE_NOT_ENROLLED");
        this.employeeId = employeeId;
    }

    private final UUID employeeId;

    public UUID getEmployeeId() {
        return employeeId;
    }
}
