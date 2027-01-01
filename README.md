# FairQueue

FairQueue is a university resource allocation platform built as a Java modular monolith. It combines conflict-safe reservations with explainable allocation and fairness policies, then surfaces the result through a React application.

## Current implementation

- Java 25 / Spring Boot 4.2.0 backend.
- PostgreSQL schema managed by Flyway.
- BCrypt password hashing, HTTP Basic authentication, user registration, and organization membership checks.
- Organization-scoped resource management and reservation creation, listing, and cancellation.
- Database-level exclusion constraint prevents overlapping confirmed reservations on the same resource, including concurrent requests.
- Pure Java half-open interval model and explainable weighted fairness scorer.
- Eligibility-aware priority ranking and a best-fit resource matching heuristic.
- Testcontainers integration test races simultaneous PostgreSQL reservation inserts.
- Responsive React dashboard connected to registration, organization-scoped resources, and reservations.
- Docker Compose PostgreSQL service and Spring Actuator health endpoint.

This repository is being developed incrementally. Waiting-list promotion, rescheduling, availability calendars, analytics, notifications, advanced organization membership management, and full end-to-end scenarios remain upcoming milestones and are not represented as complete features.

## Requirements

- Java 25.
- Docker Engine with Compose, or PostgreSQL 18.7.
- Node.js 24 or newer for the frontend.
- Maven 3.6.3 or newer; `backend/mvnw.cmd` bootstraps Maven 3.9.12 on Windows.

Spring Boot 4.2.0 is a released version and supports Java 25. Spring Boot manages Spring, Hibernate, and PostgreSQL driver dependency versions. Flyway PostgreSQL support is provided by its separate database module.

## Run locally

```powershell
docker compose up -d postgres
cd backend
./mvnw.cmd test
./mvnw.cmd spring-boot:run
```

The default local database is `jdbc:postgresql://localhost:5432/fairqueue`, user `fairqueue`, password `fairqueue-dev`. Set `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` to override it. Do not use the development password outside a local environment.

Run the frontend with `cd frontend; npm install; npm run dev`. It uses `http://localhost:8080` by default; set `VITE_API_URL` to use another API address. The backend permits `http://localhost:5173` by default; set `FAIRQUEUE_CORS_ALLOWED_ORIGIN` to change it.

## Design notes

See [architecture and integrity decisions](docs/architecture.md), the [initial database model](docs/database.md), and the [OpenAPI contract](docs/openapi.yaml). The booking interval convention is `[start, end)`: an ending time equal to another booking's starting time is not a conflict. PostgreSQL enforces this invariant independently of API checks. API credentials are sent with HTTP Basic; use TLS outside local development.
