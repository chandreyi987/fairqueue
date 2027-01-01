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

## Initial schema

The first Flyway migration establishes organizations, users, memberships, resources, reservations, pending requests, and audit events. Membership and organization identifiers are included in tenant-facing records. Later slices will add availability windows, maintenance, notifications, policy configuration, and allocation history when their workflows are implemented.
