# Java Coding and Design rule
- SOLID for code design
- DDD as the architecture design
- OpenAPI for controllers, Jakarta Bean Validation for controller input (`zh_CN` default i18n), unified `GlobalExceptionHandler`
- MapStruct (`CmsMapperConfig`) for `Entity <-> Domain` and `DTO <-> Command/View` conversions
- Java 25 records, sealed types, pattern matching, flexible constructor bodies, virtual threads, and `StructuredTaskScope` via `common.concurrent.BoundedFanOut`

## DDD & Engineering Rules

**1. Name business predicates on the aggregate and sink invariants into value objects.**
Application services orchestrate; they do not inline business rules. No `article.publicationState() == PUBLISHED && revision.reviewState() == APPROVED` in a service — that is a named predicate on the aggregate (e.g. `liveFrozen(Revision)`, `requireSlugMutable(String)`). Wrap validated concepts in pure-Java value objects (`SiteCode`, `ColumnCode`, `TagName`, `ArticleSlug`, `OriginalFilename`, `StaffUsername`, `PasswordPolicy`, `ReviewDecision`, etc.). Services authorize, load, delegate judgment to the domain, persist, assemble.

**2. Model business failures with `ErrorCode` + unified `BusinessException` handled by a single `GlobalExceptionHandler`.**
Never create module-specific exception subclasses or per-module `@RestControllerAdvice` handlers. Each module defines an `ErrorCode` enum implementing `cn.tripcrm.cms.server.common.error.ErrorCode` (error code, HTTP status, ordered `messageArgNames()`), and throws `BusinessException` (with `withStatus`, `withCause`, `invalidField`, `withProperty` as needed). `GlobalExceptionHandler` + `ProblemDetailFactory` + `ProblemResponseWriter` resolve RFC 7807 `ProblemDetail` responses with `Accept-Language` i18n (`zh_CN` default, `en` supported) while preserving `code`, `errors`, `errorMessages`, and domain extension properties.

**3. Bind cross-entity invariants in one domain call.**
When one operation advances two related versions, the aggregate produces both in a single call returning a record (e.g. `beginEditingWhileLive(...)` → `LiveEdit(Article, Revision)`). Services never compute the two versions separately and risk them drifting.

**4. Catch optimistic-lock and constraint conflicts in adapters; translate cleanly via `BusinessException`.**
Persistence that can hit unique constraints or optimistic-lock misses (`update == 0`) is caught in `*RepositoryAdapter` and translated to `BusinessException` with the module's conflict `ErrorCode`. Resolve actor usernames in application services when needed; never leak raw SQL errors or duplicate-key exceptions to HTTP responses.

**5. Validate controller inputs with Bean Validation + `@InvalidRequestCode`, and map via MapStruct.**
Every request DTO and query parameter object uses Jakarta Bean Validation annotations with `{validation.<ERROR_KEY>}` message templates, and controllers declare `@Valid` plus `@InvalidRequestCode` (startup-verified by `InvalidRequestCodeValidator`). Persistence and web conversions live in MapStruct `@Mapper(config = CmsMapperConfig.class)` interfaces; domain records keep pure Java without Lombok/Spring/JPA annotations.

**6. Confine preview structured concurrency to `common.concurrent.BoundedFanOut`.**
Java 25 `StructuredTaskScope` (JEP 505, `--enable-preview`) is used solely inside `BoundedFanOut` on virtual threads with explicit concurrency permits, wave/aggregation timeouts, and zero implicit `ThreadLocal` propagation. Never hold an open `@Transactional` database connection across a fan-out boundary.

**7. Comments explain why, and flag deliberately-kept operational risk.**
Domain-method javadoc states the invariant and any operational risk kept on purpose (e.g. "published slug change 404s old links; no 301 this phase"). This is domain knowledge, not throwaway implementation notes.