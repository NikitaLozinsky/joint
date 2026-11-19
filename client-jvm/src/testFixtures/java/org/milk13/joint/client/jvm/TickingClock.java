package org.milk13.joint.client.jvm;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * A clock for tests that moves one second forward each time it is read, so that "used last" is
 * always in the order of the calls (no sleeping between them, no ties).
 */
public final class TickingClock extends Clock {

    private Instant now = Instant.now().minusSeconds(3_600);

    @Override
    public synchronized Instant instant() {
        now = now.plusSeconds(1);
        return now;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }
}
