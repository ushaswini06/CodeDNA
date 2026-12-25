package com.codedna.backend.submission;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Backend-only client for the Judge0 sandboxed execution API.
 * Credentials and base URL remain exclusively on the backend.
 */
@Service
public class Judge0Service {

    private static final Logger log = LoggerFactory.getLogger(Judge0Service.class);
    private static final int MAX_OUTPUT_CHARS = 4096;
    private static final double MAX_CPU_TIME_SECONDS = 5.0;
    private static final int MAX_MEMORY_KB = 262144;

    private final RestClient restClient;
    private final Judge0Properties properties;

    @Autowired
    public Judge0Service(Judge0Properties properties) {
        this.properties = properties;
        HttpClient httpClient = HttpClient.newBuilder()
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

    Judge0Service(RestClient restClient, Judge0Properties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public Judge0SubmissionResult submitSync(
            Judge0Language language,
            String sourceCode,
            String stdin,
            String expectedOutput,
            int timeLimitMs,
            int memoryLimitKb) {
        Map<String, Object> payload = buildPayload(
                language, sourceCode, stdin, expectedOutput, timeLimitMs, memoryLimitKb);

        try {
            RestClient.RequestBodySpec req = restClient.post()
                    .uri("/submissions?base64_encoded=true&wait=true")
                    .contentType(MediaType.APPLICATION_JSON);
            applyAuthHeaders(req);

            Judge0ApiResponse response = req.body(payload).retrieve().body(Judge0ApiResponse.class);
            if (response == null) {
                return Judge0SubmissionResult.unavailable("Judge0 returned an empty response.");
            }
            return mapApiResponse(response);
        } catch (RestClientException ex) {
            log.warn("Judge0 synchronous execution failed: {}", ex.getMessage());
            return Judge0SubmissionResult.unavailable(
                    "Code execution service is temporarily unavailable or timed out.");
        }
    }

    public String submitAsync(
            Judge0Language language,
            String sourceCode,
            String stdin,
            String expectedOutput,
            int timeLimitMs,
            int memoryLimitKb) {
        Map<String, Object> payload = buildPayload(
                language, sourceCode, stdin, expectedOutput, timeLimitMs, memoryLimitKb);

        try {
            RestClient.RequestBodySpec req = restClient.post()
                    .uri("/submissions?base64_encoded=true&wait=false")
                    .contentType(MediaType.APPLICATION_JSON);
            applyAuthHeaders(req);

            Judge0TokenResponse response = req.body(payload).retrieve().body(Judge0TokenResponse.class);
            if (response == null || response.token() == null || response.token().isBlank()) {
                return null;
            }
            return response.token();
        } catch (RestClientException ex) {
            log.warn("Judge0 async submission dispatch failed: {}", ex.getMessage());
            return null;
        }
    }

    public Judge0SubmissionResult fetchResult(String token) {
        if (token == null || token.isBlank()) {
            return Judge0SubmissionResult.unavailable("Missing execution token.");
        }
        try {
            RestClient.RequestHeadersSpec<?> req = restClient.get()
                    .uri("/submissions/{token}?base64_encoded=true", token);
            applyAuthHeaders(req);

            Judge0ApiResponse response = req.retrieve().body(Judge0ApiResponse.class);
            if (response == null) {
                return Judge0SubmissionResult.unavailable("Judge0 returned an empty result.");
            }
            return mapApiResponse(response);
        } catch (RestClientException ex) {
            log.warn("Judge0 result polling failed: {}", ex.getMessage());
            return Judge0SubmissionResult.unavailable(
                    "Code execution service timed out while retrieving results.");
        }
    }

    private void applyAuthHeaders(RestClient.RequestHeadersSpec<?> spec) {
        if (properties.apiKey() != null && !properties.apiKey().isBlank()) {
            spec.header("X-RapidAPI-Key", properties.apiKey());
            spec.header("X-Auth-Token", properties.apiKey());
        }
        if (properties.apiHost() != null && !properties.apiHost().isBlank()) {
            spec.header("X-RapidAPI-Host", properties.apiHost());
        }
    }

    private Map<String, Object> buildPayload(
            Judge0Language language,
            String sourceCode,
            String stdin,
            String expectedOutput,
            int timeLimitMs,
            int memoryLimitKb) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("language_id", language.getJudge0Id());
        payload.put("source_code", encodeBase64(sourceCode));
        if (stdin != null) {
            payload.put("stdin", encodeBase64(stdin));
        }
        if (expectedOutput != null) {
            payload.put("expected_output", encodeBase64(expectedOutput));
        }
        double cpuSeconds = Math.min(MAX_CPU_TIME_SECONDS, Math.max(0.5, timeLimitMs / 1000.0));
        int boundedMemory = Math.min(MAX_MEMORY_KB, Math.max(16384, memoryLimitKb));
        payload.put("cpu_time_limit", cpuSeconds);
        payload.put("memory_limit", boundedMemory);
        return payload;
    }

    private Judge0SubmissionResult mapApiResponse(Judge0ApiResponse response) {
        int statusId = response.status() != null ? response.status().id() : 13;
        SubmissionStatus mapped = mapStatusId(statusId);

        Integer runtimeMs = parseRuntimeMs(response.time());
        Integer memoryKb = response.memory();
        String stdout = sanitizeOutput(decodeBase64(response.stdout()));
        String stderr = sanitizeOutput(decodeBase64(response.stderr()));
        String compileOutput = sanitizeOutput(decodeBase64(response.compile_output()));
        String message = sanitizeOutput(decodeBase64(response.message()));

        if (mapped == SubmissionStatus.RUNTIME_ERROR && (stderr == null || stderr.isBlank()) && message != null) {
            stderr = message;
        }

        return new Judge0SubmissionResult(
                mapped,
                stdout,
                stderr,
                compileOutput,
                runtimeMs,
                memoryKb,
                response.token());
    }

    static SubmissionStatus mapStatusId(int statusId) {
        if (statusId == 1 || statusId == 2) {
            return SubmissionStatus.RUNNING;
        }
        if (statusId == 3) {
            return SubmissionStatus.ACCEPTED;
        }
        if (statusId == 4) {
            return SubmissionStatus.WRONG_ANSWER;
        }
        if (statusId == 5) {
            return SubmissionStatus.TIME_LIMIT_EXCEEDED;
        }
        if (statusId == 6) {
            return SubmissionStatus.COMPILATION_ERROR;
        }
        if (statusId >= 7 && statusId <= 12) {
            return SubmissionStatus.RUNTIME_ERROR;
        }
        return SubmissionStatus.EXECUTION_UNAVAILABLE;
    }

    private static Integer parseRuntimeMs(String timeSeconds) {
        if (timeSeconds == null || timeSeconds.isBlank()) {
            return null;
        }
        try {
            double seconds = Double.parseDouble(timeSeconds.trim());
            return (int) Math.round(seconds * 1000.0);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String encodeBase64(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodeBase64(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return null;
        }
        String cleaned = encoded.replaceAll("\\s+", "");
        try {
            return new String(Base64.getDecoder().decode(cleaned), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            return encoded;
        }
    }

    static String sanitizeOutput(String raw) {
        if (raw == null) {
            return null;
        }
        // Strip NUL bytes and non-printable control chars except tab, LF, CR
        String cleaned = raw.replace("\0", "")
                .replaceAll("[\\x01-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]", "");
        if (cleaned.length() > MAX_OUTPUT_CHARS) {
            return cleaned.substring(0, MAX_OUTPUT_CHARS) + "\n... [output truncated]";
        }
        return cleaned;
    }

    public record Judge0SubmissionResult(
            SubmissionStatus status,
            String stdout,
            String stderr,
            String compileOutput,
            Integer runtimeMs,
            Integer memoryKb,
            String token
    ) {
        public static Judge0SubmissionResult unavailable(String reason) {
            return new Judge0SubmissionResult(
                    SubmissionStatus.EXECUTION_UNAVAILABLE, null, reason, null, null, null, null);
        }
    }

    public record Judge0TokenResponse(String token) {
    }

    public record Judge0StatusInfo(int id, String description) {
    }

    public record Judge0ApiResponse(
            String token,
            String stdout,
            String stderr,
            String compile_output,
            String message,
            String time,
            Integer memory,
            Judge0StatusInfo status
    ) {
    }
}

