package org.milk13.joint.server.auth;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.server.JointException;

/** One fixed window per server process. Charge both counters before password hashing. */
final class LoginLimits {
    private static final long WINDOW = TimeUnit.MINUTES.toNanos(1);
    private static final int MAX_KEYS = 8192;
    private final Map<String, Integer> addresses = new HashMap<>();
    private final Map<String, Integer> names = new HashMap<>();

    private final LongSupplier clock;
    private long start;

    LoginLimits(LongSupplier clock) {
        this.clock = clock;
    }

    synchronized void check(String address, String username) {
        long now = clock.getAsLong();
        if (addresses.isEmpty() || now - start >= WINDOW) {
            start = now;
            addresses.clear();
            names.clear();
        }
        // Registered names are at most 32 ASCII characters, compared with SQLite NOCASE.
        String name = username == null || username.length() > 32 ? "" : username.toLowerCase(Locale.ROOT);
        if (!allow(addresses, address, 60) || !allow(names, name, 10)) {
            throw new Limited(Math.ceilDiv(WINDOW - (now - start), 1_000_000_000L));
        }
    }

    private static boolean allow(Map<String, Integer> counts, String key, int limit) {
        int count = counts.getOrDefault(key, 0);
        if (count >= limit || (count == 0 && counts.size() >= MAX_KEYS)) {
            return false;
        }
        counts.put(key, count + 1);
        return true;
    }

    static final class Limited extends JointException {
        final long retryAfter;

        Limited(long retryAfter) {
            super(ErrorCodes.RATE_LIMITED, "Too many login attempts");
            this.retryAfter = retryAfter;
        }
    }
}
