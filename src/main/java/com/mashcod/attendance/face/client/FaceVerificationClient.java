package com.mashcod.attendance.face.client;

import com.mashcod.attendance.face.client.dto.EmbeddingResponse;
import com.mashcod.attendance.face.client.dto.LivenessCheckResponse;
import com.mashcod.attendance.face.client.dto.VerifyRequest;
import com.mashcod.attendance.face.client.dto.VerifyResponse;
import com.mashcod.attendance.face.config.FaceServiceProperties;
import com.mashcod.attendance.face.exception.FaceServiceException;
import com.mashcod.attendance.face.exception.FaceServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

@Component
public class FaceVerificationClient {

    private static final Logger log = LoggerFactory.getLogger(FaceVerificationClient.class);

    private final WebClient webClient;
    private final String apiKey;

    public FaceVerificationClient(FaceServiceProperties properties) {
        this.apiKey = properties.getApiKey();
        this.webClient = WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader("X-API-Key", properties.getApiKey())
                .build();
    }

    public EmbeddingResponse generateEmbedding(byte[] imageBytes, String filename, String contentType) {
        try {
            MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
            org.springframework.core.io.ByteArrayResource resource = new org.springframework.core.io.ByteArrayResource(imageBytes) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };
            parts.add("file", resource);

            return webClient.post()
                    .uri("/api/v1/face-service/embeddings")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .bodyValue(parts)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, response -> Mono.error(handleError(response)))
                    .bodyToMono(EmbeddingResponse.class)
                    .block();
        } catch (WebClientResponseException ex) {
            throw handleError(ex);
        } catch (Exception ex) {
            throw new FaceServiceUnavailableException("Face service embedding call failed", ex);
        }
    }

    public VerifyResponse verifyEmbeddings(VerifyRequest request) {
        try {
            return webClient.post()
                    .uri("/api/v1/face-service/verify")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, response -> Mono.error(handleError(response)))
                    .bodyToMono(VerifyResponse.class)
                    .block();
        } catch (WebClientResponseException ex) {
            throw handleError(ex);
        } catch (Exception ex) {
            throw new FaceServiceUnavailableException("Face service verify call failed", ex);
        }
    }

    public LivenessCheckResponse checkLiveness(byte[] imageBytes, String filename, String contentType) {
        try {
            MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
            org.springframework.core.io.ByteArrayResource resource = new org.springframework.core.io.ByteArrayResource(imageBytes) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };
            parts.add("file", resource);

            return webClient.post()
                    .uri("/api/v1/face-service/liveness/check")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .bodyValue(parts)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, response -> Mono.error(handleError(response)))
                    .bodyToMono(LivenessCheckResponse.class)
                    .block();
        } catch (WebClientResponseException ex) {
            throw handleError(ex);
        } catch (Exception ex) {
            throw new FaceServiceUnavailableException("Face service liveness call failed", ex);
        }
    }

    private FaceServiceException handleError(ClientResponse response) {
        return new FaceServiceException(
                "Face service returned error: " + response.statusCode(),
                "FACE_SERVICE_ERROR_" + response.statusCode().value()
        );
    }

    private FaceServiceException handleError(WebClientResponseException ex) {
        String body = ex.getResponseBodyAsString();
        log.warn("Face service error: status={} body={}", ex.getStatusCode(), body);
        return new FaceServiceException(
                "Face service error: " + ex.getStatusCode() + " - " + body,
                "FACE_SERVICE_ERROR_" + ex.getStatusCode().value()
        );
    }

    public boolean isServiceAvailable() {
        try {
            webClient.get()
                    .uri("/health")
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
