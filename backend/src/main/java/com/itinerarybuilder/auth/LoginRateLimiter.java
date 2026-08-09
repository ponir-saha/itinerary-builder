package com.itinerarybuilder.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import org.springframework.stereotype.Component;

/**
 * In-memory sliding-window limiter for failed login attempts, keyed by client IP + email.
 * Single-instance scope only — fine for this app's current deployment shape (no Redis/shared
 * cache in the stack); a multi-instance deployment would need a shared store instead.
 */
@Component
public class LoginRateLimiter {
    private static final int MAX_ATTEMPTS = 10;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final ConcurrentHashMap<String, Deque<Instant>> failuresByKey = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        Deque<Instant> failures = failuresByKey.get(key);
        if (failures == null) {
            return false;
        }
        prune(failures);
        return failures.size() >= MAX_ATTEMPTS;
    }

    public void recordFailure(String key) {
        Deque<Instant> failures = failuresByKey.computeIfAbsent(key, ignored -> new ConcurrentLinkedDeque<>());
        failures.addLast(Instant.now());
        prune(failures);
    }

    public void recordSuccess(String key) {
        failuresByKey.remove(key);
    }

    private void prune(Deque<Instant> failures) {
        Instant cutoff = Instant.now().minus(WINDOW);
        while (true) {
            Instant oldest = failures.peekFirst();
            if (oldest == null || oldest.isAfter(cutoff)) {
                break;
            }
            failures.pollFirst();
        }
    }
}
