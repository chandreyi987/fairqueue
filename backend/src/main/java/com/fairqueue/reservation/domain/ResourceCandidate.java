package com.fairqueue.reservation.domain;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record ResourceCandidate(UUID resourceId, String category, int capacity,
                                boolean active, Set<String> capabilities,
                                List<TimeInterval> unavailableIntervals) { }
