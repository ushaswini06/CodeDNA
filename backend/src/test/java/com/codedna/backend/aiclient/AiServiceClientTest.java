package com.codedna.backend.aiclient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiHintRequest;
import com.codedna.backend.aiclient.dto.AiInternalDtos.FastApiHintResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AiServiceClientTest {

    private MockRestServiceServer server;
    private AiServiceClient aiServiceClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ai.test");
        server = MockRestServiceServer.bindTo(builder).build();
        aiServiceClient = new AiServiceClient(
                builder.build(),
                new AiServiceProperties("http://ai.test", "test-internal-secret", 5000, 15000));
    }

    @Test
    void generateHintSendsInternalKeyAndParsesResponse() {
        String json = """
                {
                  "hint_level": 1,
                  "title": "Use a Hash Map",
                  "hint": "Store visited numbers for O(1) lookup.",
                  "focus_area": "Hashing",
                  "next_step_question": "What key-value pair would you store?"
                }
                """;

        server.expect(requestTo("http://ai.test/internal/ai/v1/hints"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-API-Key", "test-internal-secret"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        FastApiHintResponse resp = aiServiceClient.generateHint(new FastApiHintRequest(
                "Two Sum", "Find pair", "java", "class Solution {}", 1, List.of()));

        assertThat(resp.hintLevel()).isEqualTo(1);
        assertThat(resp.focusArea()).isEqualTo("Hashing");
        server.verify();
    }

    @Test
    void throwsAiServiceExceptionWhenFastApiUnavailable() {
        server.expect(requestTo("http://ai.test/internal/ai/v1/hints"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThatThrownBy(() -> aiServiceClient.generateHint(new FastApiHintRequest(
                "Two Sum", "Find pair", "java", "", 1, List.of())))
                .isInstanceOf(AiServiceException.class);
    }

    @Test
    void throwsAiServiceExceptionWhenApiKeyMissing() {
        AiServiceClient unconfigured = new AiServiceClient(
                RestClient.builder().baseUrl("http://ai.test").build(),
                new AiServiceProperties("http://ai.test", "", 5000, 15000));

        assertThatThrownBy(() -> unconfigured.generateHint(new FastApiHintRequest(
                "Two Sum", "Find pair", "java", "", 1, List.of())))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("not configured");
    }
}

