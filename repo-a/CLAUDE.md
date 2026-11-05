# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

`cms-server` — Spring Boot 4.1.x web service (group `cn.tripcrm.cms`), built with Gradle (Kotlin DSL) and **Java 25** (toolchain in `build.gradle.kts`). PostgreSQL via Spring Data JPA, **Flyway as the only schema authority** (`ddl-auto=none`), Spring Security with cookie sessions stored in **Redis via Spring Session**, Actuator, Spring Cache, and springdoc-openapi (Swagger UI). Request threads run on virtual threads with a fixed 20-connection Hikari pool. Lombok is available via annotation processing.

## Commands

```bash
./gradlew build              # compile + run tests
./gradlew test               # run all tests
./gradlew test --tests "cn.tripcrm.cms.server.<ClassName>"   # single test class
./gradlew test --tests "cn.tripcrm.cms.server.<ClassName>.<methodName>"  # single test
./gradlew bootRun            # run the application
./gradlew bootRun --args='--spring.profiles.active=dev'   # ... with SQL + parameter binding logs and build/app.log
./gradlew bootJar            # package the executable jar
```

The default profile is deliberately quiet (no SQL/parameter logging, no log file): parameter binding logs would write password hashes into the log. Keep anything that dumps request payloads in `application-dev.yml`.

Note: integration tests run at the HTTP seam — a real application context plus Testcontainers PostgreSQL (`postgres:17`) and Redis (`redis:7-alpine`) started by `src/test/java/.../support/HttpApiSeamTest.java`, driven by a real `java.net.http` client. Docker must be running for `./gradlew test`.

## Architecture Rules (mandatory)

All new code in this repo must follow these conventions:

- **DDD + SOLID**: model the domain with explicit domain objects, aggregates, and repositories; keep persistence, application services, and interfaces (inbound/outbound adapters) separated. Do not let an anemic layering or a giant controller/service class absorb the logic.
- **No logic dumps**: never put whole pieces of logic into one method or one class. Decompose behavior into small, single-responsibility methods/classes (e.g., separate validators, assemblers, mappers, and domain services).
- **Full OOD/OOP**: favor behavior-carrying objects over static utility procedures; let domain objects own invariants and state transitions.
- **Java 25 features**: use modern language features where they fit (records, sealed types + pattern matching, virtual-thread-aware code, text blocks, enhanced switch, records for DTOs/event payloads, etc.).
- **Concurrency**: use **virtual threads** (`Executors.newVirtualThreadPerTaskExecutor()`, `Thread.startVirtualThread`, or `@Bean`-based virtual thread executors) and **Structured Concurrency** (`StructuredTaskScope`) for concurrent fan-out/join instead of ad-hoc thread pools.
- **ScopedValue instead of ThreadLocal**: pass request-scoped context (e.g., current user, correlation id, tenant) with `java.lang.ScopedValue` — explicitly replace any ThreadLocal-based context propagation.

## Suggested package layout

Root package `cn.tripcrm.cms.server` — organize by layer, not by framework:

- `.../domain/` — entities, value objects, domain services, repository interfaces (ports)
- `.../application/` — use-case/application services that orchestrate the domain
- `.../infrastructure/` — JPA adapters (repository impls), Redis/session, external REST clients (adapters), persistence config
- `.../interfaces/` (or `.../api`) — REST controllers, DTOs, request/response mapping (inbound adapters)

Keep Spring framework types out of the domain layer; adapters live in infrastructure/interfaces and wire in via Spring.

## Agent skills

### Issue tracker

Issues and specs live as local markdown files under `.scratch/<feature>/`. See `docs/agents/issue-tracker.md`.

### Triage labels

The five canonical role strings, used verbatim as a `Status:` line in each issue file. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
