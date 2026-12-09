package com.mashcod.attendance.face.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class VerifyResponse {

    @JsonProperty("match")
    private boolean match;
    @JsonProperty("similarity")
    private double similarity;
    @JsonProperty("threshold")
    private double threshold;
    @JsonProperty("model")
    private String model;
    @JsonProperty("modelVersion")
    private String modelVersion;
    @JsonProperty("embeddingVersion")
    private int embeddingVersion;

    public VerifyResponse() {
    }

    public boolean isMatch() {
        return match;
    }

    public void setMatch(boolean match) {
        this.match = match;
    }

    public double getSimilarity() {
        return similarity;
    }

    public void setSimilarity(double similarity) {
        this.similarity = similarity;
    }

    public double getThreshold() {
        return threshold;
    }

    public void setThreshold(double threshold) {
        this.threshold = threshold;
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
}
