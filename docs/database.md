# Database model

PostgreSQL schema (`V1__foundation.sql` and `V2__waiting_list_and_notifications.sql`):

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
  ORGANIZATION ||--o{ NOTIFICATION : scopes
  APP_USER ||--o{ NOTIFICATION : receives
  RESERVATION_REQUEST ||--o{ FAIRNESS_SCORE : scored
  ORGANIZATION { uuid id PK string name }
  APP_USER { uuid id PK string email UK string password_hash }
  ORGANIZATION_MEMBER { uuid organization_id PK uuid user_id PK string role }
  RESOURCE { uuid id PK uuid organization_id FK string name int capacity }
  RESERVATION { uuid id PK uuid organization_id FK uuid resource_id FK uuid user_id FK timestamp starts_at timestamp ends_at string status }
  RESERVATION_REQUEST { uuid id PK uuid organization_id FK uuid resource_id FK uuid user_id FK timestamp starts_at timestamp ends_at int priority string status }
  AUDIT_LOG { uuid id PK uuid organization_id FK uuid actor_user_id FK string action json details }
  NOTIFICATION { uuid id PK uuid organization_id FK uuid user_id FK string type string title timestamp created_at timestamp read_at }
  FAIRNESS_SCORE { uuid id PK uuid organization_id FK uuid reservation_request_id FK float score timestamp calculated_at }
```

Confirmed reservations and temporary offers share a partial GiST exclusion constraint over the resource ID and half-open time range. This is the race-safe invariant; application availability checks cannot replace it. Offers point to their held reservation and expire after 15 minutes, after which the scheduler releases the hold and evaluates the next eligible request. Organization-scoped indexes and foreign keys keep tenant boundaries explicit.
