# SmartDesk

Support-ticket system built as a set of Spring Boot services. Milestone 1: **ticket-service** (REST API + PostgreSQL), fully containerized.

## Stack
Java 21 · Spring Boot 4.2 · Spring Data JPA · PostgreSQL 16 · Flyway · Docker (multi-stage) · Docker Compose

## Run
Needs Docker only.

```bash
cp .env.example .env        # then set a real DB_PASSWORD
docker compose up -d --build --wait
```

API: http://localhost:8080 · Health: http://localhost:8080/actuator/health

Stop: `docker compose down` (data kept) · `docker compose down -v` (data deleted).

## API

| Method | Path | Body | Success |
|---|---|---|---|
| POST | `/api/tickets` | `{"title","description","priority"}` | 201 + `Location` |
| GET | `/api/tickets` | - | 200 list (by id) |
| GET | `/api/tickets/{id}` | - | 200 |
| PATCH | `/api/tickets/{id}/status` | `{"status"}` | 200 |

- `priority`: `LOW` · `MEDIUM` · `HIGH`
- `status`: `OPEN` · `IN_PROGRESS` · `RESOLVED` (new tickets start `OPEN`)
- Errors use RFC 9457 `ProblemDetail`: 404 missing ticket, 400 validation (field `errors` map) or bad enum/JSON.

```bash
curl -i -X POST localhost:8080/api/tickets -H "Content-Type: application/json" \
  -d '{"title":"Login page broken","description":"500 on submit","priority":"HIGH"}'
curl -X PATCH localhost:8080/api/tickets/1/status -H "Content-Type: application/json" -d '{"status":"IN_PROGRESS"}'
```

## Design notes
- Schema owned by Flyway migrations; Hibernate only validates (`ddl-auto: validate`).
- Entity never exposed: request/response DTOs are records.
- Image: Maven build stage + JRE Alpine runtime, non-root user, dependency layer cached before source.
- Compose: app waits for DB health check; secrets come from git-ignored `.env`.

## Roadmap
M2 Redis cache · M3 Kafka events + notification-service · M4 API gateway · M5 Testcontainers tests + CI
