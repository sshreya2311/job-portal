package com.jobportal.security;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginRateLimiterTest {

    private final LoginRateLimiter limiter =
            new LoginRateLimiter(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    private void useAllAttempts(String key) {
        for (int i = 0; i < LoginRateLimiter.MAX_ATTEMPTS; i++) {
            limiter.acquire(key);
        }
    }

    @Test
    void sixthAttemptIsRejected() {
        useAllAttempts("a");

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> limiter.acquire("a"));

        assertEquals(429, ex.getStatusCode().value());
    }

    @Test
    void otherKeysAreNotAffected() {
        useAllAttempts("a");

        assertDoesNotThrow(() -> limiter.acquire("b"));
    }

    @Test
    void successfulLoginResetsTheCount() {
        useAllAttempts("a");
        limiter.reset("a");

        assertDoesNotThrow(() -> limiter.acquire("a"));
    }
}
