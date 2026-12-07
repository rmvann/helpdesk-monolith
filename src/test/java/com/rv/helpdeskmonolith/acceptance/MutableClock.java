package com.rv.helpdeskmonolith.acceptance;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/** A real clock that acceptance tests can move forward, e.g. to get past the 1-minute undo window. */
public class MutableClock extends Clock {

    private Duration offset = Duration.ZERO;

    public synchronized void advance(Duration amount) {
        offset = offset.plus(amount);
    }

    public synchronized void reset() {
        offset = Duration.ZERO;
    }

    @Override
    public ZoneId getZone() {
        return ZoneId.systemDefault();
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public synchronized Instant instant() {
        return Instant.now().plus(offset);
    }
}
