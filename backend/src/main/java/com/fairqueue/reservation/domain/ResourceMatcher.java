package com.fairqueue.reservation.domain;

import java.util.Comparator;
import java.util.List;

/** Feasibility filter plus best-fit ordering; this is a greedy heuristic, not a global optimum. */
public final class ResourceMatcher {
    private ResourceMatcher() { }

    public static List<ResourceCandidate> match(ResourceRequest request, List<ResourceCandidate> resources) {
        return resources.stream()
                .filter(ResourceCandidate::active)
                .filter(resource -> resource.category().equalsIgnoreCase(request.category()))
                .filter(resource -> resource.capacity() >= request.minimumCapacity())
                .filter(resource -> resource.capabilities().containsAll(request.requiredCapabilities()))
                .filter(resource -> resource.unavailableIntervals().stream().noneMatch(request.interval()::overlaps))
                .sorted(Comparator.comparingInt(ResourceCandidate::capacity)
                        .thenComparing(ResourceCandidate::resourceId))
                .toList();
    }
}
