# ADR 0004: Authentication and authorization in resource services

## Status
Accepted

## Decision
- Every service verifies JWTs itself (OAuth2 resource server, keys from auth-service's JWKS).
  A future API gateway adds routing and rate limiting but is not the only security layer.
- Deny by default: anything not explicitly allowed is rejected.
- Two levels of authorization:
    1. Coarse, in the filter chain: which roles may call which endpoint.
    2. Fine-grained, in the application layer: which objects the caller may touch.
- The application layer receives a Requester (id + staff flag), never Spring Security types.
- Identity comes only from the verified token, never from request bodies.
- A ticket the caller may not see is reported as 404, not 403, so ids cannot be probed.
- Customers are always scoped to their own tickets in the database query itself.

## Consequences
- Roles are read from the token, so a role change takes effect when the old token expires (<= 15 min).
- Services start and run without auth-service; they only need it to fetch keys (cached by the decoder).