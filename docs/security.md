# Security

Written for: engineers who need to understand how identity, tokens and service trust work in this sample.

## Overview

| Concern | Mechanism | Where |
|---|---|---|
| User authentication | Form login backed by the MySQL `users` table | claim-service |
| Client authorization | OAuth 2.0 Authorization Code + PKCE (public client) | claim-service `/oauth2/*` |
| Service-to-service auth | OAuth 2.0 Client Credentials (confidential client) | claim-service → policy/payment |
| API protection | JWT bearer tokens (RS256) validated by resource servers | all services |
| Role checks | `roles` claim mapped to `ROLE_*` authorities | claim-service, shared library |
| Scope checks | `scope` claim mapped to `SCOPE_*` authorities | policy-service, payment-service |

## Authorization server (claim-service)

`claim-service` is both the authorization server and a resource server. `SecurityConfig` defines two filter chains:

1. **Order 1 – authorization server endpoints** (`/oauth2/authorize`, `/oauth2/token`, `/oauth2/jwks`). Unauthenticated browser requests are redirected to `/login`.
2. **Order 2 – application.** `/login` and `/error` are public. `/api/tasks/**` requires `ROLE_ADJUSTER`. Other `/api/**` requires authentication. Unauthenticated `/api` calls receive `401` rather than a login redirect.

CSRF is disabled only for `/api/**` (token-authenticated) and the authorization server endpoints. Login forms keep CSRF protection.

### Registered clients (seeded by `DataSeeder`)

| Client | Type | Grants | Scopes | Auth method |
|---|---|---|---|---|
| `claims-ui` | Public | `authorization_code`, `refresh_token` | `claims.read`, `claims.write` | none, PKCE required (`requireProofKey`) |
| `claim-service` | Confidential | `client_credentials` | `policies.evaluate`, `payments.create` | `client_secret_basic` |

The client secret defaults to `claim-service-secret` and can be set with `CLAIM_SERVICE_CLIENT_SECRET`.

### Authorization Code + PKCE flow

1. The UI generates a random `code_verifier`, derives `code_challenge = BASE64URL(SHA256(verifier))`, and stores a random `state`.
2. The browser opens `/oauth2/authorize` with `response_type=code`, `code_challenge_method=S256`, the state, and the requested scopes.
3. After login, the server redirects to `http://localhost:3000/callback?code=…&state=…`.
4. The UI checks `state`, then posts the code and `code_verifier` to `/oauth2/token`.
5. The access token is kept in `sessionStorage`.

There is no client secret for the UI because PKCE protects the code exchange.

### Service token (client credentials)

`ServiceTokenProvider` (shared library) requests a token with Basic auth and `grant_type=client_credentials`, using the scopes `policies.evaluate payments.create`. It caches the token and refreshes it 30 seconds before expiry. `CorrelationIdFilter` headers are forwarded on these calls.

## Tokens

- Algorithm: RS256. Keys come from an RSA 2048-bit pair generated at startup (`AuthorizationServerConfig.jwkSource`). Restarting claim-service invalidates all tokens.
- Public keys are served at `/oauth2/jwks`. Resource servers use `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` and do not call the issuer at request time.
- User access tokens carry a `roles` claim with the user's `ROLE_*` authorities, added by `rolesClaimCustomizer`.
- Client-credentials tokens have no `roles` claim.

## Authority mapping (`InsuranceJwtAuthenticationConverter`)

Every resource server maps:

- `scope` / `scp` → `SCOPE_<name>` (e.g. `SCOPE_policies.evaluate`)
- `roles` → authorities exactly as written (e.g. `ROLE_ADJUSTER`)

## Per-service access rules

| Service | Endpoint | Rule |
|---|---|---|
| claim-service | `/api/claims/**` | authenticated; claimants see only their own claims, adjusters see all |
| claim-service | `/api/tasks/**` | `ROLE_ADJUSTER` |
| policy-service | `/internal/**` | `SCOPE_policies.evaluate`; everything else denied |
| payment-service | `/internal/**` | `SCOPE_payments.create`; everything else denied |

Policy-service and payment-service are stateless (`SessionCreationPolicy.STATELESS`) with no form login.

## Demo users

| User | Password | Role |
|---|---|---|
| `alice` | `password` | `ROLE_CLAIMANT` |
| `bob` | `password` | `ROLE_ADJUSTER` |

Passwords are stored BCrypt-encoded (`DelegatingPasswordEncoder`). The seeding code is idempotent and runs on every start.

## CORS

Allowed origins come from `UI_ORIGINS` (default `http://localhost:3000`). Allowed methods: `GET`, `POST`, `OPTIONS`. Allowed headers: `Authorization`, `Content-Type`, `X-Correlation-Id`.

## Hardening before real use

- Replace demo passwords and the client secret; load secrets from a secret manager, not environment defaults.
- Persist the signing key (or use a KMS) so tokens survive restarts.
- Add token expiry and refresh policy review (defaults are Spring's: access token 5 minutes, refresh token 60 minutes).
- Enforce the `adjusters` candidate group against the caller's roles rather than relying only on the endpoint check.
- Enable HTTPS everywhere; the local setup uses plain HTTP.
