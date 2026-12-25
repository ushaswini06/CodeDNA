package com.codedna.backend.health;

import java.time.Instant;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reports real application and PostgreSQL connectivity status.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private static final String SERVICE_NAME = "codedna-backend";

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public ResponseEntity<HealthResponse> checkHealth() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (Integer.valueOf(1).equals(result)) {
                return ResponseEntity.ok(new HealthResponse(
                        SERVICE_NAME,
                        "UP",
                        "UP",
                        "Application and PostgreSQL database are reachable.",
                        Instant.now()));
            }
        } catch (DataAccessException ex) {
            // Do not leak SQL or connection credential details in API responses.
        }

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new HealthResponse(
                        SERVICE_NAME,
                        "DEGRADED",
                        "DOWN",
                        "Application is running, but PostgreSQL database is unreachable.",
                        Instant.now()));
    }
}

