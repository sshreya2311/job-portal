package com.jobportal.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Allows 5 login attempts per key in a 15 minute window; a successful login resets the count.
 * Held in memory: it resets on restart and is not shared between instances.
 */
@Component
public class LoginRateLimiter {

    static final int MAX_ATTEMPTS = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private record Attempts(int count, Instant windowStart) {}

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginRateLimiter() {
        this(Clock.systemUTC());
    }

    LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Counts this attempt and throws 429 if the key is over the limit. Atomic per key. */
    public void acquire(String key) {
        Instant now = clock.instant();

        // stop the map growing without bound
        if (attempts.size() > 10_000) {
            attempts.values().removeIf(a -> expired(a, now));
        }

        Attempts current = attempts.compute(key, (k, a) ->
                a == null || expired(a, now)
                        ? new Attempts(1, now)
                        : new Attempts(a.count() + 1, a.windowStart()));

        if (current.count() > MAX_ATTEMPTS) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many login attempts. Try again later.");
        }
    }

    public void reset(String key) {
        attempts.remove(key);
    }

    private boolean expired(Attempts a, Instant now) {
        return !now.isBefore(a.windowStart().plus(WINDOW));
    }
}
