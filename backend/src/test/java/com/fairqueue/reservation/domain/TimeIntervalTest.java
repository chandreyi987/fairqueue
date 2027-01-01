package com.fairqueue.reservation.domain;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TimeIntervalTest {
    private final Instant t = Instant.parse("2027-01-01T10:00:00Z");
    @Test void detectsPartialAndContainedOverlap() {
        var a = new TimeInterval(t, t.plusSeconds(3600));
        assertTrue(a.overlaps(new TimeInterval(t.plusSeconds(1800), t.plusSeconds(5400))));
        assertTrue(a.overlaps(new TimeInterval(t.plusSeconds(600), t.plusSeconds(900))));
    }
    @Test void adjacentIntervalsDoNotOverlap() {
        assertFalse(new TimeInterval(t, t.plusSeconds(60)).overlaps(new TimeInterval(t.plusSeconds(60), t.plusSeconds(120))));
    }
    @Test void rejectsEmptyInterval() {
        assertThrows(IllegalArgumentException.class, () -> new TimeInterval(t, t));
    }
}
