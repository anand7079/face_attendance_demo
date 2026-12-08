package com.mashcod.attendance.face.client.dto;

public class ProcessingInfo {

    private double durationMs;
    private int faceCount;
    private boolean qualityAccepted;

    public ProcessingInfo() {
    }

    public double getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(double durationMs) {
        this.durationMs = durationMs;
    }

    public int getFaceCount() {
        return faceCount;
    }

    public void setFaceCount(int faceCount) {
        this.faceCount = faceCount;
    }

    public boolean isQualityAccepted() {
        return qualityAccepted;
    }

    public void setQualityAccepted(boolean qualityAccepted) {
        this.qualityAccepted = qualityAccepted;
    }
}
