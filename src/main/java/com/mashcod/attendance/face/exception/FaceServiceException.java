package com.mashcod.attendance.face.exception;

public class FaceServiceException extends RuntimeException {

    private final String errorCode;

    public FaceServiceException(String message) {
        this(message, "FACE_SERVICE_ERROR");
    }

    public FaceServiceException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public FaceServiceException(String message, Throwable cause, String errorCode) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
