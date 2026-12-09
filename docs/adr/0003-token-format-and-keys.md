# ADR 0003: Access tokens and signing keys

## Status
Accepted

## Decision
- Access tokens are JWTs signed with RS256 (RSA key pair).
- auth-service holds the private key. Other services verify with the public key,
  fetched from /.well-known/jwks.json. They can verify tokens but never create them.
- Tokens are short-lived (15 minutes) and contain no personal data:
  sub (user id), roles, iss, iat, exp, jti.
- Login failures are indistinguishable (same status, same message, similar timing).
- The application layer depends on a TokenIssuer interface; the JWT library
  lives in an infrastructure adapter.

## Consequences
- Dev uses an ephemeral key generated at startup: restarting auth-service
  invalidates all tokens. Production loads keys from a secret store and rotates
  them using the key id (kid) with an overlap period.
- No refresh tokens or revocation yet; short expiry limits the damage of a leaked token.
- Login rate limiting is not implemented yet (planned).