package com.mashcod.attendance.employee;

public class EmployeeAccountAlreadyExistsException extends RuntimeException {

    public EmployeeAccountAlreadyExistsException(String message) {
        super(message);
    }
}
