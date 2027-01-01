package com.fairqueue.reservation.domain;

import java.time.Instant;
import java.util.Objects;

/** A non-empty half-open interval [start, end); adjacent bookings do not overlap. */
public record TimeInterval(Instant start, Instant end) {
    public TimeInterval {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) throw new IllegalArgumentException("start must be before end");
    }

    public boolean overlaps(TimeInterval other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
