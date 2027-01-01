package com.fairqueue.reservation.domain;

import java.util.Set;

public record ResourceRequest(String category, int minimumCapacity,
                              Set<String> requiredCapabilities, TimeInterval interval) { }
