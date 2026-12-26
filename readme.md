# Task Manager REST API

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![H2](https://img.shields.io/badge/H2-in--memory-1E5BA8)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white)
![Tests](https://img.shields.io/badge/tests-34%20passing-brightgreen)
![Maven](https://img.shields.io/badge/Maven-wrapper-C71A36?logo=apachemaven&logoColor=white)

A clean, production-style REST API for managing tasks: full CRUD, filtering, pagination, a status workflow with
enforced transitions, validation and consistent error responses. It is the first project of my Java backend
portfolio and focuses on getting the fundamentals right: layered architecture, DTOs, testing on every layer.

## Table of contents

- [Highlights](#highlights)
- [Features](#features)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [API](#api)
- [Testing](#testing)
- [What I learned](#what-i-learned)
- [Next steps](#next-steps)

## Highlights

- **Layered architecture** (controller → service → repository) with DTOs, a mapper and a global exception handler
- **Status state machine** in the domain: illegal transitions answer `409 Conflict`
- **Dynamic filtering** with JPA Specifications + pagination and sorting
- **Optimistic locking** (`@Version`) against lost updates
- **34 tests** on three levels: unit, web slice and full integration

## Features

- Full CRUD for tasks (`/api/v1/tasks`)
- Filtering (status, priority, title search, due date), pagination and sorting
- Task status workflow with enforced transition rules (`TODO → IN_PROGRESS → DONE`, `CANCELLED`)
- Request validation with clear, field-level error messages
- Global exception handling with a consistent JSON error format
- "Overdue" flag computed for open tasks past their due date
- Optimistic locking (`@Version`) to prevent lost updates
- OpenAPI / Swagger UI documentation
- Health check via Spring Boot Actuator
- H2 in-memory DB for zero-setup local runs, PostgreSQL for the `prod` profile
- Dockerfile + docker-compose
- 34 tests: unit (JUnit 5 + Mockito), web layer (`@WebMvcTest`), integration (`@SpringBootTest`)

## Architecture

```mermaid
flowchart LR
    Client([HTTP client]) --> C[TaskController]
    C -->|DTO + @Valid| S[TaskService]
    S --> M[TaskMapper]
    S --> R[TaskRepository<br/>+ TaskSpecifications]
    S --> D[Task entity<br/>TaskStatus state machine]
    R --> DB[(H2 / PostgreSQL)]
    C -. exceptions .-> E[GlobalExceptionHandler]
    E -. JSON error .-> Client
```

| Package      | Responsibility |
|--------------|----------------|
| `controller` | HTTP layer: routing, validation trigger, status codes |
| `service`    | Business logic and transaction boundaries |
| `repository` | Data access (Spring Data JPA + Specifications) |
| `domain`     | JPA entity and business rules (status transitions) |
| `dto`        | Request/response objects (Java records) |
| `mapper`     | Entity ↔ DTO conversion |
| `exception`  | Custom exceptions and global error handler |
| `config`     | OpenAPI and `Clock` beans |

### Status workflow

```mermaid
stateDiagram-v2
    [*] --> TODO
    TODO --> IN_PROGRESS
    IN_PROGRESS --> TODO
    IN_PROGRESS --> DONE
    TODO --> CANCELLED
    IN_PROGRESS --> CANCELLED
    DONE --> [*]
    CANCELLED --> [*]
```

`DONE` and `CANCELLED` are final. An invalid transition returns `409 Conflict`.

### Design patterns

| Pattern | Where | Why |
|---------|-------|-----|
| Layered architecture | all packages | Separation of concerns; each layer can change independently |
| Repository | `TaskRepository` | Hides persistence details behind an interface |
| Service layer + DI | `TaskService` / `TaskServiceImp` | Controllers depend on an abstraction; easy to mock in tests |
| DTO | `dto` package | API contract is decoupled from the database model |
| Mapper | `TaskMapper` | Conversion logic in one place |
| Builder | `Task.builder()` | Readable creation of objects with optional fields |
| State (enum-based) | `TaskStatus` | Each status defines its allowed next statuses |
| Specification | `TaskSpecifications` | Composable, dynamic query filters |
| Controller Advice | `GlobalExceptionHandler` | Centralised, consistent error responses |

## Tech stack

| Area | Technology |
|------|------------|
| Language | Java 17 (records) |
| Framework | Spring Boot 3.5: Web, Data JPA, Validation, Actuator |
| Persistence | Hibernate, H2 (dev), PostgreSQL (prod profile) |
| API docs | springdoc-openapi (Swagger UI) |
| Testing | JUnit 5, Mockito, AssertJ, `@WebMvcTest`, `@SpringBootTest` |
| Build / run | Maven Wrapper, Docker, docker-compose |

## Getting started

**Requirements:** Java 17. Maven is optional (the Maven Wrapper is included).

```bash
# Run tests
./mvnw test            # Windows: mvnw.cmd test

# Start the app (H2 in-memory DB)
./mvnw spring-boot:run
```

Then open:

- Swagger UI: http://localhost:8080/swagger-ui.html
- H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:taskdb`, user `sa`, empty password)
- Health: http://localhost:8080/actuator/health

**With PostgreSQL via Docker:**

Copy `.env.example` to `.env` and set `DB_USER` and `DB_PASSWORD`, then run:

```bash
docker compose up --build
```

## API

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST   | `/api/v1/tasks` | Create a task |
| GET    | `/api/v1/tasks` | List tasks (filters + pagination) |
| GET    | `/api/v1/tasks/{id}` | Get a task |
| PUT    | `/api/v1/tasks/{id}` | Update title, description, priority, due date (requires current `version`) |
| PATCH  | `/api/v1/tasks/{id}/status` | Change status |
| DELETE | `/api/v1/tasks/{id}` | Delete a task |

Query parameters for `GET /api/v1/tasks`: `status`, `priority`, `search`, `dueBefore` (yyyy-MM-dd), `page`, `size`, `sort` (e.g. `sort=dueDate,asc`).

### Examples

```bash
# Create
curl -X POST http://localhost:8080/api/v1/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"Prepare CV","description":"For internship","priority":"HIGH","dueDate":"2030-01-15"}'

# List high-priority tasks, sorted by due date
curl "http://localhost:8080/api/v1/tasks?priority=HIGH&sort=dueDate,asc"

# Start working on it
curl -X PATCH http://localhost:8080/api/v1/tasks/1/status \
  -H "Content-Type: application/json" -d '{"status":"IN_PROGRESS"}'
```

### Error format

```json
{
  "timestamp": "2026-01-10T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/tasks",
  "fieldErrors": { "title": "Title is required" }
}
```

## Testing

```bash
./mvnw test
```

| Level | Class | What it checks |
|-------|-------|----------------|
| Domain unit | `TaskTest` | builder defaults, allowed and forbidden status transitions |
| Service unit (Mockito) | `TaskServiceImplTest` | business logic with a mocked repository |
| Web slice (`@WebMvcTest`) | `TaskControllerTest` | routing, validation errors, status codes, JSON shape |
| Integration (`@SpringBootTest`) | `TaskApiIntegrationTest` | the whole stack with a real H2 database |

**34 tests**, all green.

## What I learned

- How to split an application into layers and why entities should never leave the service layer (DTO + mapper)
- Putting business rules (allowed status changes) into the domain instead of the controller
- Building dynamic queries with JPA Specifications, and pagination/sorting with `Pageable`
- Bean Validation and a single `@RestControllerAdvice` for consistent, readable errors
- Optimistic locking with `@Version` and what a "lost update" is
- Injecting a `Clock` so time-dependent code can be tested
- The test pyramid: fast unit tests, focused web-slice tests, a few full integration tests
- Running the same app on H2 locally and PostgreSQL in Docker with Spring profiles

## Next steps

- Users and JWT authentication (Spring Security), each user sees only their own tasks
- Flyway migrations instead of `ddl-auto`
- Testcontainers for PostgreSQL integration tests
- GitHub Actions CI pipeline
