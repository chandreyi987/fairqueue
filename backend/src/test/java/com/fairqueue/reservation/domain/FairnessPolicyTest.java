package com.fairqueue.reservation.domain;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FairnessPolicyTest {
    @Test void waitingRaisesScoreAndHistoryPenaltyIsCappedAndExplainable() {
        var policy = new FairnessPolicy(2, 10, 1.5, Duration.ofHours(1), 3);
        var now = Instant.parse("2027-01-01T12:00:00Z");
        var candidate = new AllocationCandidate(UUID.randomUUID(), 1, now.minus(Duration.ofHours(1)), 9, true);
        var score = policy.explain(candidate, now);
        assertEquals(7.5, score.total());
        assertEquals(10, score.waitingComponent());
        assertEquals(4.5, score.historyPenalty());
        assertTrue(policy.explain(new AllocationCandidate(candidate.requestId(), 9, now, 0, false), now).total() < 0);
    }
}
