package com.codedna.backend.aiclient;

import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiCodeReviewRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiCodeReviewResponse;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiHintRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiHintResponse;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiMistakeRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiMistakeResponse;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiRecommendationRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiRecommendationResponse;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateRunRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiSimulateRunResponse;
import java.net.http.HttpClient;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Internal HTTP client for Spring Boot -> Python FastAPI AI service calls.
 * Authenticates via X-Internal-API-Key without ever logging secrets or source code.
 */
@Service
public class AiServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AiServiceClient.class);

    private final RestClient restClient;
    private final AiServiceProperties properties;

    @Autowired
    public AiServiceClient(AiServiceProperties properties) {
        this.properties = properties;
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(properties.connectTimeoutMs()))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(properties.readTimeoutMs()));

        String normalizedBaseUrl = properties.baseUrl().replaceAll("/+$", "");
        this.restClient = RestClient.builder()
                .baseUrl(normalizedBaseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    AiServiceClient(RestClient restClient, AiServiceProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public FastApiHintResponse generateHint(FastApiHintRequest request) {
        return post("/internal/ai/v1/hints", request, FastApiHintResponse.class);
    }

    public FastApiCodeReviewResponse reviewCode(FastApiCodeReviewRequest request) {
        return post("/internal/ai/v1/code-review", request, FastApiCodeReviewResponse.class);
    }

    public FastApiMistakeResponse analyzeMistake(FastApiMistakeRequest request) {
        return post("/internal/ai/v1/analyze-mistake", request, FastApiMistakeResponse.class);
    }

    public FastApiRecommendationResponse recommendPractice(FastApiRecommendationRequest request) {
        return post("/internal/ai/v1/recommendations", request, FastApiRecommendationResponse.class);
    }

    public FastApiSimulateRunResponse simulateRun(FastApiSimulateRunRequest request) {
        return post("/internal/ai/v1/simulate-run", request, FastApiSimulateRunResponse.class);
    }

    private <T> T post(String uri, Object body, Class<T> responseType) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new AiServiceException("AI service authentication key is not configured.");
        }

        try {
            T response = restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Internal-API-Key", properties.apiKey())
                    .body(body)
                    .retrieve()
                    .body(responseType);

            if (response == null) {
                throw new AiServiceException("AI service returned an empty response.");
            }
            return response;
        } catch (RestClientException ex) {
            log.warn("AI service call to {} failed: {}", uri, ex.getMessage());
            throw new AiServiceException(
                    "AI mentor service is temporarily unavailable. Please try again shortly.");
        }
    }
}

