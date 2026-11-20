# Java Coding and Design rule
- SOLID for code design
- DDD as the architecutre design
- OpenAPI for controllers, validation for controller input, unified exception handling
- using Java 25 features
- virtual thread for concurrency
- scopedvalue for cross code block data sharing

## DDD Rules

**1. Name business predicates on the aggregate.**
Application services orchestrate; they do not inline business rules. No `article.publicationState() == PUBLISHED && revision.reviewState() == APPROVED` in a service — that is a named predicate on the aggregate (e.g. `liveFrozen(Revision)`, `requireSlugMutable(String)`). Services authorize, load, delegate judgment to the domain, persist, assemble.

**2. Model domain failures as types; match by type in the HTTP advice.**
Each distinct business failure is a named subtype of a `sealed` exception hierarchy, carrying its own fields — never a field + string reason code on a generic `InvalidData`. The HTTP advice `switch` matches by type, not by `"CODE".equals(reason())`. Only field-format validation with no business meaning stays on `InvalidData`.

**3. Bind cross-entity invariants in one domain call.**
When one operation advances two related versions, the aggregate produces both in a single call returning a record (e.g. `beginEditingWhileLive(...)` → `LiveEdit(Article, Revision)`). Services never compute the two versions separately and risk them drifting.

**4. Catch optimistic-lock conflicts; never leak raw infrastructure ids.**
Persistence that can throw `VersionConflict` is wrapped; the service translates it via a dedicated conflict exception that resolves a username. Raw `Long` account ids never reach the HTTP response.

**5. Comments explain why, and flag deliberately-kept operational risk.**
Domain-method javadoc states the invariant and any operational risk kept on purpose (e.g. "published slug change 404s old links; no 301 this phase"). This is domain knowledge, not throwaway implementation notes.