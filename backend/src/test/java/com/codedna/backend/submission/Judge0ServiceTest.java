package com.codedna.backend.submission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class Judge0ServiceTest {

    private MockRestServiceServer server;
    private Judge0Service judge0Service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://judge0.test");
        server = MockRestServiceServer.bindTo(builder).build();
        Judge0Properties props = new Judge0Properties(
                "http://judge0.test",
                "test-secret-key",
                "judge0.test",
                3000,
                5000,
                65536,
                10240,
                15);
        judge0Service = new Judge0Service(builder.build(), props);
    }

    @Test
    void languageMappingSupportsAllFourLanguages() {
        assertThat(Judge0Language.fromKey("java").getJudge0Id()).isEqualTo(62);
        assertThat(Judge0Language.fromKey("python").getJudge0Id()).isEqualTo(71);
        assertThat(Judge0Language.fromKey("cpp").getJudge0Id()).isEqualTo(54);
        assertThat(Judge0Language.fromKey("javascript").getJudge0Id()).isEqualTo(63);

        assertThatThrownBy(() -> Judge0Language.fromKey("ruby"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported language");
    }

    @Test
    void submitSyncDecodesAcceptedResponseAndSendsAuthHeaders() {
        String encodedStdout = Base64.getEncoder().encodeToString("42\n".getBytes(StandardCharsets.UTF_8));
        String json = """
                {
                  "token": "tok-123",
                  "stdout": "%s",
                  "stderr": null,
                  "compile_output": null,
                  "time": "0.032",
                  "memory": 14200,
                  "status": { "id": 3, "description": "Accepted" }
                }
                """.formatted(encodedStdout);

        server.expect(requestTo("http://judge0.test/submissions?base64_encoded=true&wait=true"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-RapidAPI-Key", "test-secret-key"))
                .andExpect(header("X-RapidAPI-Host", "judge0.test"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        Judge0Service.Judge0SubmissionResult result = judge0Service.submitSync(
                Judge0Language.JAVA, "class Solution {}", "1 2", "42\n", 2000, 262144);

        assertThat(result.status()).isEqualTo(SubmissionStatus.ACCEPTED);
        assertThat(result.stdout()).isEqualTo("42\n");
        assertThat(result.runtimeMs()).isEqualTo(32);
        assertThat(result.memoryKb()).isEqualTo(14200);
        server.verify();
    }

    @Test
    void statusMappingCoversWrongAnswerTleCompileAndRuntimeErrors() {
        assertThat(Judge0Service.mapStatusId(1)).isEqualTo(SubmissionStatus.RUNNING);
        assertThat(Judge0Service.mapStatusId(2)).isEqualTo(SubmissionStatus.RUNNING);
        assertThat(Judge0Service.mapStatusId(3)).isEqualTo(SubmissionStatus.ACCEPTED);
        assertThat(Judge0Service.mapStatusId(4)).isEqualTo(SubmissionStatus.WRONG_ANSWER);
        assertThat(Judge0Service.mapStatusId(5)).isEqualTo(SubmissionStatus.TIME_LIMIT_EXCEEDED);
        assertThat(Judge0Service.mapStatusId(6)).isEqualTo(SubmissionStatus.COMPILATION_ERROR);
        assertThat(Judge0Service.mapStatusId(11)).isEqualTo(SubmissionStatus.RUNTIME_ERROR);
        assertThat(Judge0Service.mapStatusId(13)).isEqualTo(SubmissionStatus.EXECUTION_UNAVAILABLE);
    }

    @Test
    void submitSyncReturnsExecutionUnavailableWhenJudge0Errors() {
        server.expect(requestTo("http://judge0.test/submissions?base64_encoded=true&wait=true"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        Judge0Service.Judge0SubmissionResult result = judge0Service.submitSync(
                Judge0Language.PYTHON, "print(1)", "", "1", 2000, 262144);

        assertThat(result.status()).isEqualTo(SubmissionStatus.EXECUTION_UNAVAILABLE);
        assertThat(result.stderr()).contains("unavailable");
    }

    @Test
    void sanitizeOutputStripsControlCharsAndTruncatesLongText() {
        String dirty = "hello\u0000\u0007world\n";
        assertThat(Judge0Service.sanitizeOutput(dirty)).isEqualTo("helloworld\n");

        String huge = "a".repeat(5000);
        String sanitized = Judge0Service.sanitizeOutput(huge);
        assertThat(sanitized).endsWith("[output truncated]");
        assertThat(sanitized.length()).isLessThan(4200);
    }
}

