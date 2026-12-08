package com.mashcod.attendance.employee;

public class ActiveEmployeeLimitReachedException extends RuntimeException {

    public ActiveEmployeeLimitReachedException(String message) {
        super(message);
    }
}
