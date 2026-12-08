# ADR 0002: Authentication architecture

## Status
Accepted

## Context
Several services need to know who the caller is. We need one place that owns
identity, and a way for other services to verify callers without calling it
on every request.

## Decision
- A dedicated auth-service owns users and credentials (its own database).
- It issues short-lived JWT access tokens signed with an asymmetric key (RS256).
  Other services verify tokens with the public key (JWKS) and never see passwords
  or the private key.
- Passwords are stored only as BCrypt hashes. The domain never sees raw passwords.
- Public registration always creates the lowest role (CUSTOMER). Roles are never
  taken from client input.
- User ids are random UUIDs (not guessable or enumerable).
- Monorepo: one repository, one folder per service, one root docker-compose.
- One PostgreSQL server for local dev, but one database and user per service.

## Consequences
- Services are decoupled from auth-service at request time (stateless verification).
- Token revocation before expiry is not possible without extra machinery; we
  accept short token lifetimes instead.
- Dev shortcut: one Postgres container shared locally. Production uses separate
  database instances per service.