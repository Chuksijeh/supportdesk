# ADR 0001: Service architecture style

## Status
Accepted

## Context
SupportDesk is built as microservices. We need a consistent internal structure
for each service that is simple, testable, and easy to split further.

## Decision
- One service per bounded context, each owning its own database.
- Inside a service: package-by-feature with layers web -> application -> domain.
- Business rules live in domain entities; services orchestrate use cases.
- DTOs (Java records) at the API boundary; entities are never exposed.

## Consequences
- JPA annotations on domain entities (pragmatic coupling to JPA, accepted).
- Features can be extracted into separate services with little rework.