package com.mashcod.attendance.employee;

public class EmployeeCodeAlreadyExistsException extends RuntimeException {

    public EmployeeCodeAlreadyExistsException(String message) {
        super(message);
    }
}
