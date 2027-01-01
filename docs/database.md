# Database model

Initial PostgreSQL schema (`V1__foundation.sql`):

```mermaid
erDiagram
  ORGANIZATION ||--o{ ORGANIZATION_MEMBER : has
  APP_USER ||--o{ ORGANIZATION_MEMBER : joins
  ORGANIZATION ||--o{ RESOURCE : owns
  ORGANIZATION ||--o{ RESERVATION : scopes
  RESOURCE ||--o{ RESERVATION : booked_for
  APP_USER ||--o{ RESERVATION : requests
  ORGANIZATION ||--o{ RESERVATION_REQUEST : scopes
  RESOURCE ||--o{ RESERVATION_REQUEST : requested_for
  APP_USER ||--o{ RESERVATION_REQUEST : submits
  ORGANIZATION ||--o{ AUDIT_LOG : records
  APP_USER ||--o{ AUDIT_LOG : acts
  ORGANIZATION { uuid id PK string name }
  APP_USER { uuid id PK string email UK string password_hash }
  ORGANIZATION_MEMBER { uuid organization_id PK uuid user_id PK string role }
  RESOURCE { uuid id PK uuid organization_id FK string name int capacity }
  RESERVATION { uuid id PK uuid organization_id FK uuid resource_id FK uuid user_id FK timestamp starts_at timestamp ends_at string status }
  RESERVATION_REQUEST { uuid id PK uuid organization_id FK uuid resource_id FK uuid user_id FK timestamp starts_at timestamp ends_at int priority string status }
  AUDIT_LOG { uuid id PK uuid organization_id FK uuid actor_user_id FK string action json details }
```

Confirmed reservations have a partial GiST exclusion constraint over the resource ID and half-open time range. This is the race-safe invariant; application availability checks cannot replace it. Organization-scoped indexes and foreign keys keep the tenant boundary explicit. Migration tests and tenant API authorization will be added with the persistence and identity slices.
