package com.hacktrack.auth;

import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.TOO_MANY_REQUESTS;

@Component
class RecoveryLimits {
    private final Map<String, Integer> counts = new HashMap<>();
    private long window;

    synchronized void check(String key, int limit) {
        long current = System.currentTimeMillis() / 900_000;
        if (window != current) {
            counts.clear();
            window = current;
        }
        int requests = counts.getOrDefault(key, 0);
        if (requests >= limit || (requests == 0 && counts.size() >= 50_000)) {
            throw new ResponseStatusException(TOO_MANY_REQUESTS, "Too many attempts. Try again in 15 minutes.");
        }
        counts.put(key, requests + 1);
    }
}
