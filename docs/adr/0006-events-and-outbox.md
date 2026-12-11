# ADR 0006: Domain events and the transactional outbox

## Status
Accepted

## Decision
- Services publish domain events: immutable facts, named in the past tense
  (ticket.opened, ticket.status-changed). Consumers react; nobody is called.
- Events are modelled as a sealed interface of records, with a stable wire name.
- Dual writes are forbidden: a service never updates its database and a broker
  in one step. It writes the event to an outbox table in the SAME transaction
  as the state change; a separate relay publishes outbox rows to Kafka (Bit 12).
- Delivery is at-least-once. Consumers must be idempotent (dedupe on eventId).
- The Kafka message key is the ticket id, so events of one ticket stay in order.
- Events carry the minimum personal data (ids, ticket title, no email addresses).

## Consequences
- A ticket change and its event commit together or not at all.
- Events appear on the broker slightly after the commit (eventual consistency).
- Duplicates are possible, so every consumer needs a dedupe strategy.