package com.mashcod.attendance.face.client.dto;

import java.util.List;

public class VerifyRequest {

    private String model;
    private String modelVersion;
    private int embeddingVersion;
    private List<Double> enrolledEmbedding;
    private List<Double> probeEmbedding;

    public VerifyRequest() {
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(String modelVersion) {
        this.modelVersion = modelVersion;
    }

    public int getEmbeddingVersion() {
        return embeddingVersion;
    }

    public void setEmbeddingVersion(int embeddingVersion) {
        this.embeddingVersion = embeddingVersion;
    }

    public List<Double> getEnrolledEmbedding() {
        return enrolledEmbedding;
    }

    public void setEnrolledEmbedding(List<Double> enrolledEmbedding) {
        this.enrolledEmbedding = enrolledEmbedding;
    }

    public List<Double> getProbeEmbedding() {
        return probeEmbedding;
    }

    public void setProbeEmbedding(List<Double> probeEmbedding) {
        this.probeEmbedding = probeEmbedding;
    }
}
