# claim-service

Written for: engineers working on the main application: the claims API and the `claim-review` workflow.

**Port** 8080 · **Database** MySQL `claims` · **Camunda** yes (`claim-review`) · **Auth** AWS IAM (SigV4 via `X-Iam-Auth`)

## Responsibilities

1. Accept and track claims.
2. Run the `claim-review` Camunda process, which asks policy-service for a coverage decision and payment-service to pay approved claims.
3. Expose adjuster tasks.
4. Verify IAM callers for every request (users from the UI, and other services).

## Packages

```
com.insurance.claims
├── ClaimServiceApplication        entry point (scans com.insurance)
├── config/
│   ├── SecurityConfig             stateless chain; IamAuthenticationFilter; endpoint rules
│   └── ServiceClientConfig        correlation-id forwarding on outbound calls
├── api/
│   ├── ClaimController            /api/claims
│   ├── TaskController             /api/tasks (ADJUSTER only)
│   ├── MeController               /api/me (who am I, which roles)
│   └── dto/ClaimDtos              request and response records
├── service/ClaimService           persistence + Camunda start/query/complete
├── domain/                        Claim entity, ClaimStatus, ClaimRepository
├── client/                        PolicyServiceClient, PaymentServiceClient (SigV4-signed)
└── workflow/delegates/            VerifyPolicy, IssuePayment, UpdateClaimStatus
```

Resources: `application.yml`, `processes/claim-review.bpmn`.

## REST API

| Method | Path | Who | Purpose |
|---|---|---|---|
| GET | `/api/me` | any mapped IAM principal | Returns `{ username, roles }` |
| POST | `/api/claims` | `ROLE_CLAIMANT` or `ROLE_ADJUSTER` | Submit a claim. Body: `policyNumber`, `claimAmount`, `description`. Returns `201`. |
| GET | `/api/claims` | same | Claimants: own claims. Adjusters: all claims. |
| GET | `/api/claims/{claimNumber}` | same | One claim (owner or adjuster) |
| GET | `/api/tasks` | `ROLE_ADJUSTER` | Open `claim-review` user tasks |
| POST | `/api/tasks/{taskId}/complete` | `ROLE_ADJUSTER` | Body: `approved` (required), `comment`. Returns `204`. |

Every request needs an `X-Iam-Auth` header. The UI builds it; for manual calls see "Calling the API by hand" below.

Example:

```bash
curl -X POST http://localhost:8080/api/claims \
  -H "X-Iam-Auth: $IAM_AUTH" -H "Content-Type: application/json" \
  -d '{"policyNumber":"POL-1001","claimAmount":12000,"description":"Water damage"}'
```

Calling the API by hand is awkward because the header is a SigV4 signature of an STS request. The simplest route is the UI; for scripting, reuse `IamRequestSigner` from a small Java program on the classpath, or the browser signer from `ui/src/iam.js` in Node.

## Configuration

| Property | Env var | Default | Notes |
|---|---|---|---|
| `server.port` | `CLAIM_SERVICE_PORT` | 8080 | |
| datasource URL | `MYSQL_HOST`, `MYSQL_PORT` | localhost:3306 | database `claims` |
| datasource user | `CLAIMS_DB_USER`, `CLAIMS_DB_PASSWORD` | claims / claims | |
| `services.policy.url` | `POLICY_SERVICE_URL` | http://localhost:8082 | |
| `services.payment.url` | `PAYMENT_SERVICE_URL` | http://localhost:8083 | |
| `security.iam.account-id` | `AWS_ACCOUNT_ID` | (empty: all callers rejected) | Your AWS account ID |
| `security.iam.principals` | – (YAML) | `alice: [ROLE_CLAIMANT]`, `bob: [ROLE_ADJUSTER]` | IAM user name → authorities |
| `app.cors.allowed-origins` | `UI_ORIGINS` | http://localhost:3000 | Needed only for the local dev server |

The AWS credentials used to sign outbound calls come from the default chain (`AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_SESSION_TOKEN`, `~/.aws`, or the ECS task role).

To add a user, add an entry under `security.iam.principals`, create the IAM user in your account, and restart.

## Run

```bash
docker compose up -d mysql postgres
export AWS_ACCOUNT_ID=123456789012        # your account
mvn -pl services/claim-service -am package -DskipTests
MYSQL_HOST=localhost MYSQL_PORT=3307 java -jar services/claim-service/target/claim-service-0.1.0-SNAPSHOT.jar
```

On first start it creates the `claims` table and Camunda's `ACT_*` tables.

## Notes for developers

- A claim and its process start share one transaction, so the delegates' status updates are part of the same commit.
- `ClaimService` uses the claim number as the process business key.
- The `ClaimStatus` enum and the `targetStatus` values in the BPMN must stay in sync.
- `claim-service` no longer runs an authorization server, so there is no `/oauth2/*` endpoint and no seed data for users or clients.
- Camunda needs MySQL `READ-COMMITTED`. See [database](../../docs/database.md).

See also: [security](../../docs/security.md) · [Camunda](../../docs/camunda.md) · [infrastructure](../../docs/infrastructure.md)
