package com.mashcod.attendance.face.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class EmbeddingResponse {

    @JsonProperty("status")
    private String status;

    @JsonProperty("model")
    private String model;

    @JsonProperty("modelVersion")
    private String modelVersion;

    @JsonProperty("embeddingVersion")
    private int embeddingVersion;

    @JsonProperty("dimension")
    private int dimension;

    @JsonProperty("normalization")
    private String normalization;

    @JsonProperty("embedding")
    private List<Double> embedding;

    public EmbeddingResponse() {
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public int getDimension() {
        return dimension;
    }

    public void setDimension(int dimension) {
        this.dimension = dimension;
    }

    public String getNormalization() {
        return normalization;
    }

    public void setNormalization(String normalization) {
        this.normalization = normalization;
    }

    public List<Double> getEmbedding() {
        return embedding;
    }

    public void setEmbedding(List<Double> embedding) {
        this.embedding = embedding;
    }
}
