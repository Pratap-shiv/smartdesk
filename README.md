# SmartDesk

Support-ticket system built step by step with Spring Boot. Today it has one service, **ticket-service**: a REST API on PostgreSQL with Redis caching and rate limiting, all running in Docker.

## Stack
Java 21 · Spring Boot 4.2 · Spring Data JPA · PostgreSQL 16 · Flyway · Redis 7 · Docker (multi-stage) · Docker Compose

## Run
Needs Docker only.

```bash
cp .env.example .env        # then set a real DB_PASSWORD
docker compose up -d --build --wait
```

API: http://localhost:8080 · Health: http://localhost:8080/actuator/health

Stop: `docker compose down` (data kept) · `docker compose down -v` (data deleted).

## API

| Method | Path | Body | Success | Errors |
|---|---|---|---|---|
| POST | `/api/tickets` | `{"title","description","priority"}` | 201 + `Location` | 400, 429 |
| GET | `/api/tickets` | - | 200 list (by id) | - |
| GET | `/api/tickets/{id}` | - | 200 | 404 |
| PATCH | `/api/tickets/{id}/status` | `{"status"}` | 200 | 400, 404 |

- `priority`: `LOW` · `MEDIUM` · `HIGH`
- `status`: `OPEN` · `IN_PROGRESS` · `RESOLVED` (new tickets start `OPEN`)
- Errors use RFC 9457 `ProblemDetail`: 404 missing ticket, 400 validation (field `errors` map) or bad enum/JSON, 429 too many creates (with `Retry-After`).

```bash
curl -i -X POST localhost:8080/api/tickets -H "Content-Type: application/json" \
  -d '{"title":"Login page broken","description":"500 on submit","priority":"HIGH"}'
curl -X PATCH localhost:8080/api/tickets/1/status -H "Content-Type: application/json" -d '{"status":"IN_PROGRESS"}'
```

## Caching and rate limiting

**Cache**
- `GET /api/tickets/{id}` is cached in Redis as JSON under `tickets::<id>` for 10 minutes. The list is not cached.
- A status change writes the new value to the cache (`@CachePut`), so the next read is not stale.
- PostgreSQL is the source of truth. If Redis is down, the app logs a warning and reads from the database.

| `GET` with Redis stopped | Result |
|---|---|
| Before (default timeout, no fallback) | 500 after 60 s |
| After (1 s timeout + fallback) | 200 in about 1.2 s |

- The Docker health check covers the app and PostgreSQL only, so a Redis outage does not mark the app unhealthy. `/actuator/health` still reports Redis as `DOWN`.

**Rate limit**
- Each IP can send 5 create requests per minute. After that it gets 429 with `Retry-After`.
- The counter is in Redis, so several copies of the app would share one count.
- A Lua script increases the counter and sets its expiry in one step, so a crash in between cannot block a client forever.
- If Redis is down, requests are allowed.
- Known limitation: the limit is per IP, so people behind the same network share it.

## Design notes
- Schema owned by Flyway migrations; Hibernate only validates (`ddl-auto: validate`).
- Entity never exposed: request/response DTOs are records.
- Image: Maven build stage + JRE Alpine runtime, non-root user, dependency layer cached before source.
- Compose: app waits for the PostgreSQL and Redis health checks; secrets come from git-ignored `.env`.

## Roadmap
- [x] M1 ticket-service in Docker
- [x] M2 Redis cache + rate limit
- [ ] M3 Kafka events + notification-service
- [ ] M4 API gateway
- [ ] M5 Testcontainers tests + CI
