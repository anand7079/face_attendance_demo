package com.mashcod.attendance.face.exception;

public class FaceServiceUnavailableException extends FaceServiceException {

    public FaceServiceUnavailableException(String message) {
        super(message, "FACE_SERVICE_UNAVAILABLE");
    }

    public FaceServiceUnavailableException(String message, Throwable cause) {
        super(message, cause, "FACE_SERVICE_UNAVAILABLE");
    }
}
