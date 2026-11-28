# AGENTS.md — cms-server

Take Chinese(中文) as the primary language for the interactions to the AI agent.

## Project
`cms-server`: multi-site headless CMS.
- Group `cn.tripcrm.cms`; root package `cn.tripcrm.cms.server`
- Java 25 (Gradle Toolchain), Spring Boot 4.1.x, Gradle Kotlin DSL
- PostgreSQL + Spring Data JPA; Flyway is the only schema authority; Hibernate `ddl-auto=none`
- Spring Security 7; Redis-backed cookie sessions (Spring Session)
- Spring Cache, Actuator, springdoc-openapi
- Virtual threads for request processing; HikariCP max pool size 20
- MapStruct (`CmsMapperConfig`) for `Entity <-> Domain` and `Request/View <-> DTO` mapping
- Jakarta Bean Validation with i18n (`messages.properties` default `zh_CN`, `messages_en.properties`) and unified `GlobalExceptionHandler` (`BusinessException` + `ErrorCode`, ADR-0017)
- Lombok annotation processing (restricted to JPA entities in `infrastructure.persistence`; never in `domain`)
- Java 25 `--enable-preview` enabled in Gradle (`compileJava`, `test`, `mediaHeapUploadTest`, `bootRun`) for `StructuredTaskScope` encapsulated in `common.concurrent.BoundedFanOut` (ADR-0018); production `java -jar` requires `--enable-preview`
- Companion Web UIs under `web-ui/`: `apps/frontend-ui` (port 5173) and `apps/admin-ui` (port 5174) with React 19 + TypeScript + Vite + Tailwind CSS v4, `packages/components` and `packages/ui` hold the shared UI elements and components.

Do not change dependency versions, container images, build settings, or connection-pool settings unless explicitly required.

## Commands
Docker must be running before `./gradlew test`.
```bash
./gradlew build          # runs `check`, which also runs `mediaHeapUploadTest` in a separate 320m-heap JVM
./gradlew test
./gradlew test --tests "cn.tripcrm.cms.server.<ClassName>"
./gradlew test --tests "cn.tripcrm.cms.server.<ClassName>.<methodName>"
./gradlew bootJar

# Local dev: Postgres :5433, Redis :6380, Nginx media :8081
docker compose -f docker-compose.dev.yml up -d
POSTGRES_URL=jdbc:postgresql://localhost:5433/cms_dev REDIS_PORT=6380 \
  ./gradlew bootRun --args='--spring.profiles.active=dev'   # serves on :38080
```
The `dev` profile defaults to Postgres 5432 / Redis 6379; override them as above when using `docker-compose.dev.yml`. The `dev` profile also seeds demo data (`common/seed`).

## Mock UI (Frontends)
Before working under `mock-ui/`, read `mock-ui/AGENTS.md`: commands, proxy/ports, auth/CSRF wiring, demo accounts. When design, UI, styling, tokens, themes, or accessibility are required, refer to `mock-ui/admin-ui/DESIGN.md`.

## Database
- Every schema change MUST be a Flyway migration.
- Keep `ddl-auto=none`. Never use Hibernate/JPA to create or update schema.
- DB concurrency is bounded by the 20-connection pool; virtual threads do not increase DB capacity.
- Do not hold transactions while waiting on unrelated concurrent work.

## Logging and Security
Default profile MUST NOT log: SQL, parameter bindings, request bodies, secrets/tokens/credentials/password hashes. MUST NOT write application logs to files.
- Keep dev diagnostics only in `application-dev.yml`; never enable them in default or production config.

## Testing
HTTP seam tests (`src/test/java/.../support/HttpApiSeamTest.java`) use:
- Real Spring application context
- Testcontainers `postgres:17` and `redis:7-alpine`
- Real `java.net.http.HttpClient`

Tests run concurrently (`src/test/resources/junit-platform.properties`). `MethodLevelIsolationExtension` gives each test method its own Flyway-migrated schema and Redis key prefix, so tests stay independent; use `uniqueSiteCode(...)` for site codes.

Rules:
- Test end-to-end HTTP behavior through the HTTP seam; do not replace it with mocked controller/repository tests.
- Add or update tests when behavior changes.
- Run the smallest relevant test first, then broader tests when practical.

## Architecture (DDD, SOLID, SRP)
- Domain: owns business rules, invariants, state transitions.
- Application services: orchestrate use cases and ports.
- Controllers: HTTP, Bean Validation (`@Valid` + `@InvalidRequestCode`), MapStruct mapping only.
- Infrastructure: persistence (Lombok JPA entities + MapStruct persistence mappers) and external adapters.
- No Spring, JPA, Lombok, or HTTP types in the domain layer.
- Prefer immutable records and value objects carrying behavior with small APIs.
- Business failures throw `BusinessException` with a module `ErrorCode` enum (never module exception subclasses or per-module `@RestControllerAdvice`).
- Split responsibilities into focused validators, mappers, assemblers, factories, policies, domain services, application services, repository adapters.
- See `docs/coding-rule/java.md` for the concrete DDD rules (named predicates, `ErrorCode` + `BusinessException`, atomic invariants, conflict translation, `BoundedFanOut`).

Do not create: anemic domain models, business logic in controllers, module-specific exception subclasses/advices, giant/multi-purpose classes or methods, domain behavior in static utilities, unnecessary abstractions.

## Package Structure (Package by Feature)
Organized by feature / business capability (vertical slices):
```text
cn.tripcrm.cms.server
├── <feature>       # e.g., article, column, homepage, media, site, staff, tag
│   ├── domain          # entities, value objects, aggregates, events, policies, domain services, repository ports
│   ├── application     # use cases, application services, commands, queries, transactions, port orchestration
│   ├── infrastructure  # JPA entities, repository adapters, caches, feature external adapters
│   └── interfaces      # controllers, DTOs, validation, mapping, HTTP exception handling (or api)
└── common          # shared cross-cutting concerns: platform security, request context, shared configs, base web responses
```
- Package by feature: group by business capability at the top level; keep DDD layers internal to each feature package.
- Dependencies within a feature point inward: `interfaces -> application -> domain`; `infrastructure -> application/domain`.
- Cross-feature dependencies: communicate only via application services or domain ports; never access another feature's internal infrastructure or controllers directly. Do not introduce circular dependencies between features.
- Cross-cutting concerns (e.g., security context, shared error handling, framework configs) reside in `common`.
- Wire adapters through Spring configuration.
- Use `api` instead of `interfaces` only if the module already does; never mix both within the same feature.

## Java 25
- Use records, sealed types, pattern matching, enhanced `switch`, flexible constructor bodies (JEP 513), text blocks, virtual threads, `StructuredTaskScope` (JEP 505), `ScopedValue` when they improve clarity or correctness — not for novelty.
- Prefer records for immutable domain aggregates, value objects, DTOs, commands, queries, events.
- No deprecated APIs.
- Keep `--enable-preview` aligned across Gradle (`compileJava`, `test`, `bootRun`) and production launch docs (`docs/operations.md`); confine `StructuredTaskScope` preview usage strictly inside `common.concurrent.BoundedFanOut`.

## Concurrency
- Blocking concurrent work: `Executors.newVirtualThreadPerTaskExecutor()`, `Thread.startVirtualThread(...)`, or `common.concurrent.BoundedFanOut` (`StructuredTaskScope` + `Joiner.awaitAll()`).
- Fan-out/join workflows MUST route through `common.concurrent.BoundedFanOut`, capturing immutable context values beforehand (subtasks do not inherit Spring `ThreadLocal` state).
- Every concurrent workflow MUST define: concurrency bounds, timeouts, cancellation, exception propagation, resource cleanup.
- Do not: use `StructuredTaskScope` directly outside `common.concurrent.BoundedFanOut`, create ad hoc platform-thread pools, add executors without documented need, start unbounded work, wait indefinitely, share mutable non-thread-safe state, assume virtual threads increase DB capacity.

## Request Context
- Use `ScopedValue` for project-owned immutable request context: current user, current site/tenant, correlation ID.
- No custom `ThreadLocal` propagation for these values.
- Replace project-owned `ThreadLocal` context only when compatible and within task scope.
- Do not modify context handling inside Spring, logging frameworks, or third-party libraries.

## Multi-Site Rules
This file does NOT define: site/tenant relationships, data isolation, cache/session isolation, authorization boundaries, site-context resolution.
Before changing these areas:
1. Read the relevant issue and specification.
2. Check `GLOSSARY.md` and `docs/adr/`.
3. Reuse existing terminology and behavior.
4. Ask for clarification if still undefined.

Never invent tenancy or isolation rules.

## Agent skills

### Issue tracker

Issues and specs are tracked as local Markdown files under `.scratch/`. See `docs/agents/issue-tracker.md`.

### Triage labels

Use the default labels: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, and `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

This repo uses single-context domain docs in root `GLOSSARY.md` and `docs/adr/`. See `docs/agents/domain.md`.

## Execution Rules
- Make only task-required changes.
- Do not guess business, security, persistence, tenancy, or compatibility rules.
- Ask before any undefined decision affecting domain model, schema, security, public API, or compatibility.
- Add/update tests when behavior changes; run relevant tests after changes.
- Report executed commands, actual results, and unverified items accurately.
- Never claim an unexecuted build, test, or validation passed.
