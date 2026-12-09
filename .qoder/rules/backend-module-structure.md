---
trigger: always_on
---
# Backend module folder structure

Applies to Java modules under `cms-server/src/main/java/cn/tripcrm/cms/server/<feature>/`.
`common` is the shared cross-cutting package, not a feature.

## The four layers

Every feature package contains these, and only these, at its top level:

```text
<feature>/
├── domain/          # business rules, invariants, state transitions
├── application/     # use case orchestration, transactions
├── infrastructure/  # JPA entities, adapters, external I/O
└── interfaces/      # controllers, HTTP DTOs, validation, mapping
```

Nothing else sits beside them. A new top-level folder inside a feature means a new
layer — do not invent one.

## What goes in each layer

| Layer | Sub-package | Holds |
| --- | --- | --- |
| `domain` | (root) | Aggregates and entities: identity plus behavior |
| `domain` | `value/` | Value objects: a compact constructor that validates, or a narrow behavior method. Illegal input throws `BusinessException` |
| `domain` | `query/` | Read-side criteria and filters the domain accepts |
| `domain` | `repository/` | Repository ports: interfaces only, no adapters |
| `domain` | `port/` | Outbound ports to other capabilities |
| `domain` | `error/` | The module's single `ErrorCode` enum |
| `application` | `write/` | Use cases that change state |
| `application` | `query/` | Use cases that only read |
| `application` | `dto/` | Inbound commands and outbound read models — pure data, no validation |
| `application` | `assembler/` | Builds DTOs from domain objects |
| `infrastructure` | `persistence/` | JPA entities, repository adapters, mappers |
| `interfaces` | `dto/` | Request and view records |
| `interfaces` | `validation/` | Bean Validation annotations and validators |

## The rule that decides value vs dto

A type belongs in `domain/value/` when it *rejects* bad input; it belongs in
`application/dto/` when it only *carries* data.

Concretely: `ArticleSlug` throws on a malformed slug, so it is a domain value object.
`ArticleCommand` accepts whatever the caller sends and is a DTO. Both look like plain
records — the compact constructor is the difference.

## Dependency direction

```text
interfaces → application → domain
infrastructure → application, domain
```

`domain` never imports Spring, JPA, Lombok, or HTTP types. If a class in `domain` needs
a framework type, the class belongs in `application` or `infrastructure`.

Sibling packages inside one layer (`application/query` importing
`application/write`) are a warning sign. Shared helpers go in a `support/` package,
matching how `wechat` already does it.

## Naming

- Repository ports end in `Repository` and live in `domain/repository/`.
- Adapters implement a port and add `Adapter` or live under `infrastructure/persistence/`.
- A class named `*Policies` must hold switchable policy objects. If it only reads
  configuration and applies defaults, name it `*Settings` instead.
- No `util` packages. A helper that belongs nowhere is behavior missing from a domain type.

This restates `cms-server/AGENTS.md` §Package Structure and `docs/coding-rule/java.md`.
Those files win if they disagree with this rule. Frontend layout is in
`web-ui-module-structure.md`.