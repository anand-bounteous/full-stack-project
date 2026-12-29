# claim-service

Written for: engineers working on the main application: claims API, the `claim-review` workflow, and the OAuth 2.0 authorization server.

**Port** 8080 · **Database** MySQL `claims` · **Camunda** yes (`claim-review`) · **Also** the OAuth 2.0 authorization server

## Responsibilities

1. Accept and track claims.
2. Run the `claim-review` Camunda process, which asks policy-service for a coverage decision and payment-service to pay approved claims.
3. Expose adjuster tasks.
4. Act as the OAuth 2.0 / OIDC authorization server for the UI and for service-to-service calls.

## Packages

```
com.insurance.claims
├── ClaimServiceApplication        entry point (scans com.insurance)
├── config/
│   ├── SecurityConfig             two filter chains: auth server, application
│   ├── AuthorizationServerConfig  JDBC clients/tokens/users, RSA JWK, roles claim
│   ├── ServiceClientConfig        service token provider, correlation-id forwarding
│   └── DataSeeder                 demo users and OAuth clients (idempotent)
├── api/
│   ├── ClaimController            /api/claims
│   ├── TaskController             /api/tasks (ADJUSTER only)
│   └── dto/ClaimDtos              request and response records
├── service/ClaimService           persistence + Camunda start/query/complete
├── domain/                        Claim entity, ClaimStatus, ClaimRepository
├── client/                        PolicyServiceClient, PaymentServiceClient
└── workflow/delegates/            VerifyPolicy, IssuePayment, UpdateClaimStatus
```

Resources: `application.yml`, `schema.sql` (OAuth and user tables), `processes/claim-review.bpmn`.

## REST API

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/api/claims` | authenticated | Submit a claim. Body: `policyNumber`, `claimAmount`, `description`. Returns `201`. |
| GET | `/api/claims` | authenticated | Claimants: own claims. Adjusters: all claims. |
| GET | `/api/claims/{claimNumber}` | owner or adjuster | One claim |
| GET | `/api/tasks` | `ROLE_ADJUSTER` | Open `claim-review` user tasks |
| POST | `/api/tasks/{taskId}/complete` | `ROLE_ADJUSTER` | Body: `approved` (required), `comment`. Returns `204`. |
| GET | `/login` | public | Login page |
| GET/POST | `/oauth2/authorize`, `/oauth2/token`, `/oauth2/jwks` | per OAuth flow | Authorization server |

Example:

```bash
curl -X POST http://localhost:8080/api/claims \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"policyNumber":"POL-1001","claimAmount":12000,"description":"Water damage"}'
```

## Configuration

| Property | Env var | Default | Notes |
|---|---|---|---|
| `server.port` | `CLAIM_SERVICE_PORT` | 8080 | |
| datasource URL | `MYSQL_HOST`, `MYSQL_PORT` | localhost:3306 | database `claims` |
| datasource user | `CLAIMS_DB_USER`, `CLAIMS_DB_PASSWORD` | claims / claims | |
| `auth.issuer` | `AUTH_ISSUER` | http://localhost:8080 | must match the URL clients reach |
| `app.cors.allowed-origins` | `UI_ORIGINS` | http://localhost:3000 | |
| `app.ui.redirect-uri` | `UI_REDIRECT_URI` | http://localhost:3000/callback | registered for `claims-ui` on first start |
| `service.auth.client-secret` | `CLAIM_SERVICE_CLIENT_SECRET` | claim-service-secret | change outside local use |
| `services.policy.url` | `POLICY_SERVICE_URL` | http://localhost:8082 | |
| `services.payment.url` | `PAYMENT_SERVICE_URL` | http://localhost:8083 | |
| `jwk-set-uri` | `AUTH_JWK_SET_URI` | http://localhost:8080/oauth2/jwks | used to validate its own tokens |

## Run

```bash
docker compose up -d mysql postgres
mvn -pl services/claim-service -am package -DskipTests
MYSQL_HOST=localhost MYSQL_PORT=3307 java -jar services/claim-service/target/claim-service-0.1.0-SNAPSHOT.jar
```

On first start it creates the OAuth/user tables, Camunda's `ACT_*` tables and the `claims` table, then seeds `alice`, `bob`, `claims-ui` and `claim-service`.

## Notes for developers

- A claim and its process start share one transaction, so the delegates' status updates are part of the same commit.
- `ClaimService` uses the claim number as the process business key.
- The `ClaimStatus` enum and the `targetStatus` values in the BPMN must stay in sync.
- Do not name a bean `authorizationService`. Camunda registers a bean with that name, so the OAuth beans use `oauth2AuthorizationService`.
- Camunda needs MySQL `READ-COMMITTED`. See [database](../../docs/database.md).

See also: [security](../../docs/security.md) · [Camunda](../../docs/camunda.md)
