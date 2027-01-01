# Architecture

FairQueue is a modular monolith. Modules follow API, application, domain, and infrastructure boundaries; the current first slice implements the reservation domain's interval and explainable fairness primitives. Domain algorithms are pure Java and do not depend on Spring or persistence.

```mermaid
flowchart LR
  Web[React client] --> API[Spring MVC API]
  API --> App[Application services]
  App --> Modules[Identity · Organizations · Resources · Reservations · Allocation · Waiting list · Analytics]
  Modules --> Domain[Pure domain algorithms]
  Modules --> Infra[JPA · PostgreSQL · Flyway]
  Infra --> DB[(PostgreSQL)]
```

## Integrity decisions

Reservations are half-open intervals `[starts_at, ends_at)`, so bookings that touch at an endpoint are compatible. The PostgreSQL exclusion constraint uses `tstzrange(..., '[)')` and GiST to reject overlapping confirmed reservations at the database boundary. This protects concurrent writers even when application checks race. The organization/resource/time index supports availability reads.

The fairness score exposes priority, waiting, and capped historical-allocation penalty components. Eligibility is a hard gate. Waiting contribution saturates at a configurable duration and the prior-allocation penalty is capped to avoid permanently excluding frequent users.

## Algorithm notes

- Interval overlap is constant time: `a.start < b.end && b.start < a.end`. Half-open bounds make adjacent slots compatible.
- Fairness scoring is `priorityWeight × priority + waitingWeight × min(waited / saturation, 1) − historyPenaltyWeight × min(previousAllocations, cap)`. Ineligible candidates receive negative infinity. Ranking is `O(n log n)` and breaks equal scores by earliest request, then UUID for deterministic output.
- Resource matching filters active resources by category, capacity, required capabilities, and interval availability, then orders feasible candidates by smallest capacity and UUID. Filtering is `O(r × u)` for `r` resources and `u` unavailable intervals per resource; sorting is `O(r log r)`. This best-fit ordering is a heuristic and does not claim a global scheduling optimum.
- Database exclusion constraint provides the final concurrent booking guarantee. A future reservation service will translate constraint violations into a conflict response and can retry a matching/wait-list decision in a separate transaction.

## Initial schema

The first Flyway migration establishes organizations, users, memberships, resources, reservations, pending requests, and audit events. Membership and organization identifiers are included in tenant-facing records. Later slices will add availability windows, maintenance, notifications, policy configuration, and allocation history when their workflows are implemented.
