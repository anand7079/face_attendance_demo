package com.mashcod.attendance.face.client.dto;

public class LivenessCheckResponse {

    private boolean success;
    private LivenessResult liveness;
    private ProcessingInfo processing;

    public LivenessCheckResponse() {
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public LivenessResult getLiveness() {
        return liveness;
    }

    public void setLiveness(LivenessResult liveness) {
        this.liveness = liveness;
    }

    public ProcessingInfo getProcessing() {
        return processing;
    }

    public void setProcessing(ProcessingInfo processing) {
        this.processing = processing;
    }
}
