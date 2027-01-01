# FairQueue

FairQueue is a university resource allocation platform built as a Java modular monolith. It combines conflict-safe reservations with explainable allocation and fairness policies, then surfaces the result through a React application.

## Current implementation

- Java 25 / Spring Boot 4.2.0 backend foundation.
- PostgreSQL schema managed by Flyway.
- Database-level exclusion constraint prevents overlapping confirmed reservations on the same resource, including concurrent requests.
- Pure Java half-open interval model and explainable weighted fairness scorer.
- Eligibility-aware priority ranking and a best-fit resource matching heuristic.
- Responsive React dashboard foundation.
- Docker Compose PostgreSQL service and Spring Actuator health endpoint.

This repository is being developed incrementally. Authentication, resource/reservation APIs, waiting-list promotion, rescheduling, analytics, API-connected frontend workflows, and end-to-end scenarios remain upcoming milestones and are not represented as complete features.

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

Run the frontend development server with `cd frontend; npm install; npm run dev`. The UI is a visual dashboard foundation; booking workflows will connect to the API as those API modules are completed.

## Design notes

See [architecture and integrity decisions](docs/architecture.md). The booking interval convention is `[start, end)`: an ending time equal to another booking's starting time is not a conflict. PostgreSQL enforces this invariant independently of API checks.
