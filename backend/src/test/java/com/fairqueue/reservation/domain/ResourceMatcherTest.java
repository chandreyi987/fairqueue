package com.fairqueue.reservation.domain;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ResourceMatcherTest {
    @Test void filtersUnavailableAndUnsuitableResourcesThenPrefersBestFit() {
        var start = Instant.parse("2027-01-01T09:00:00Z");
        var wanted = new TimeInterval(start, start.plusSeconds(3600));
        var request = new ResourceRequest("lab", 10, Set.of("linux"), wanted);
        var blocked = new ResourceCandidate(UUID.randomUUID(), "lab", 12, true, Set.of("linux"), List.of(wanted));
        var tooSmall = new ResourceCandidate(UUID.randomUUID(), "lab", 8, true, Set.of("linux"), List.of());
        var large = new ResourceCandidate(UUID.randomUUID(), "lab", 30, true, Set.of("linux"), List.of());
        var bestFit = new ResourceCandidate(UUID.randomUUID(), "lab", 12, true, Set.of("linux", "gpu"), List.of());
        var result = ResourceMatcher.match(request, List.of(blocked, tooSmall, large, bestFit));
        assertEquals(List.of(bestFit, large), result);
    }
}
