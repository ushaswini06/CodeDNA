package com.codedna.backend.submission;

import com.codedna.backend.common.RateLimitExceededException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Per-user sliding-window rate limiter to prevent unbounded Judge0 execution requests.
 */
@Component
public class ExecutionRateLimiter {

    private static final long WINDOW_SECONDS = 60L;

    private final Judge0Properties properties;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Deque<Instant>> userRequests = new ConcurrentHashMap<>();

    @Autowired
    public ExecutionRateLimiter(Judge0Properties properties) {
        this(properties, Clock.systemUTC());
    }

    ExecutionRateLimiter(Judge0Properties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void checkAllowed(UUID userId) {
        int limit = properties.rateLimitPerMinute();
        Instant now = clock.instant();
        Instant cutoff = now.minusSeconds(WINDOW_SECONDS);

        Deque<Instant> timestamps = userRequests.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= limit) {
                throw new RateLimitExceededException(
                        "Execution rate limit exceeded. Please wait a moment before running or submitting again.");
            }
            timestamps.addLast(now);
        }
    }
}

