package com.fairqueue.reservation.domain;

import java.time.Instant;
import java.util.UUID;

public record AllocationCandidate(UUID requestId, int priority, Instant requestedAt,
                                  int priorAllocations, boolean eligible) { }
