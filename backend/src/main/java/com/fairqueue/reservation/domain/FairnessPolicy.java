package com.fairqueue.reservation.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Explainable weighted score. Historical allocations reduce score with a capped penalty. */
public record FairnessPolicy(double priorityWeight, double waitingWeight,
                             double historyPenaltyWeight, Duration waitingSaturation,
                             int historyPenaltyCap) {
    public FairnessPolicy {
        if (priorityWeight < 0 || waitingWeight < 0 || historyPenaltyWeight < 0
                || waitingSaturation.isNegative() || waitingSaturation.isZero() || historyPenaltyCap < 0)
            throw new IllegalArgumentException("weights and caps must be non-negative; saturation must be positive");
    }

    public Score explain(AllocationCandidate candidate, Instant now) {
        double priority = priorityWeight * candidate.priority();
        double waitedSeconds = Math.max(0, Duration.between(candidate.requestedAt(), now).toSeconds());
        double waitingFraction = Math.min(1, waitedSeconds / waitingSaturation.toSeconds());
        double waiting = waitingWeight * waitingFraction;
        int countedHistory = Math.min(historyPenaltyCap, candidate.priorAllocations());
        double historyPenalty = historyPenaltyWeight * countedHistory;
        return new Score(candidate.eligible() ? priority + waiting - historyPenalty : Double.NEGATIVE_INFINITY,
                candidate.eligible(), priority, waiting, historyPenalty,
                candidate.eligible() ? "eligible" : "not eligible");
    }

    public List<Score> rank(List<AllocationCandidate> candidates, Instant now) {
        return candidates.stream().map(candidate -> explain(candidate, now))
                .sorted((a, b) -> Double.compare(b.total(), a.total())).toList();
    }

    public record Score(double total, boolean eligible, double priorityComponent,
                        double waitingComponent, double historyPenalty, String reason) { }
}
