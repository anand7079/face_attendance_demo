package com.mashcod.attendance.employee;

public class AccountEmailAlreadyExistsException extends RuntimeException {

    public AccountEmailAlreadyExistsException(String message) {
        super(message);
    }
}
