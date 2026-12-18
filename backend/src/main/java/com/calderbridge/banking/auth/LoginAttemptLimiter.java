package com.calderbridge.banking.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Blocks a username for a while after repeated failures. In-memory: per node, reset on restart. */
@Component
public class LoginAttemptLimiter {
    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private record State(int failures, Instant first) {}
    private final ConcurrentHashMap<String, State> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String username) {
        State s = attempts.get(key(username));
        if (s == null) return false;
        if (s.first().plus(WINDOW).isBefore(Instant.now())) { attempts.remove(key(username)); return false; }
        return s.failures() >= MAX_FAILURES;
    }
    public void failed(String username) {
        attempts.merge(key(username), new State(1, Instant.now()),
                (old, n) -> old.first().plus(WINDOW).isBefore(Instant.now()) ? n : new State(old.failures() + 1, old.first()));
    }
    public void succeeded(String username) { attempts.remove(key(username)); }
    private static String key(String u) { return u == null ? "" : u.toLowerCase(java.util.Locale.ROOT); }
}
