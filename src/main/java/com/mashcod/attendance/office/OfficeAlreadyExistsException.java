package com.mashcod.attendance.office;

public class OfficeAlreadyExistsException extends RuntimeException {

    public OfficeAlreadyExistsException(String message) {
        super(message);
    }
}
