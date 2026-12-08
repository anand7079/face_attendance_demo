package com.mashcod.attendance.face.exception;

public class FaceVerificationFailedException extends FaceServiceException {

    public FaceVerificationFailedException(String message) {
        super(message, "FACE_VERIFICATION_FAILED");
    }
}
