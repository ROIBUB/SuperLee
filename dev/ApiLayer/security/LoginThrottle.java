package ApiLayer.security;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Blocks a user name for one client address after repeated wrong passwords. */
@Component
public class LoginThrottle {
    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(5);

    private record Failures(int count, Instant last) {}

    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    public static class TooManyAttemptsException extends RuntimeException {
        public TooManyAttemptsException() {
            super("Too many failed attempts. Try again in a few minutes");
        }
    }

    public void check(String client) {
        failures.values().removeIf(f -> f.last().plus(WINDOW).isBefore(Instant.now()));
        Failures previous = failures.get(client);
        if (previous != null && previous.count() >= MAX_FAILURES) {
            throw new TooManyAttemptsException();
        }
    }

    public void failed(String client) {
        failures.merge(client, new Failures(1, Instant.now()), (old, one) -> new Failures(old.count() + 1, one.last()));
    }

    public void succeeded(String client) {
        failures.remove(client);
    }
}
