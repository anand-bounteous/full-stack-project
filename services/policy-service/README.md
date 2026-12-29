# policy-service

Written for: engineers working on coverage decisions and the `coverage-evaluation` workflow.

**Port** 8082 · **Database** PostgreSQL `policies` · **Camunda** yes (`coverage-evaluation`) · **Auth** AWS IAM (only `SVC_CLAIM` callers)

## Responsibilities

Answers one question for claim-service: is this claim amount covered by this policy? The answer comes from a Camunda process, so each decision is recorded in the engine's history.

## Packages

```
com.insurance.policy
├── PolicyServiceApplication
├── config/SecurityConfig          stateless; IamAuthenticationFilter; /internal/** needs SVC_CLAIM
├── api/PolicyInternalController   POST /internal/policies/coverage-evaluations
├── domain/                        Policy entity (status enum), PolicyRepository
└── workflow/                      PolicyLookupDelegate, SetCoverageDecisionDelegate
```

Resources: `application.yml`, `data.sql` (seed policies), `processes/coverage-evaluation.bpmn`.

## REST API

| Method | Path | Who | Body | Response |
|---|---|---|---|---|
| POST | `/internal/policies/coverage-evaluations` | `SVC_CLAIM` | `{ "policyNumber": "POL-1001", "claimAmount": 12000 }` | `{ "policyNumber", "decision", "reason", "coverageLimit" }` |

`decision` is `COVERED` or `NOT_COVERED`. `reason` is `WITHIN_LIMIT`, `CLAIM_EXCEEDS_LIMIT` or `POLICY_INACTIVE_OR_NOT_FOUND`.

Callers must present a valid `X-Iam-Auth` header from a principal mapped to `SVC_CLAIM`. Everything else is denied.

## Who may call

`security.iam.principals` maps IAM principal names to authorities:

```yaml
security:
  iam:
    account-id: ${AWS_ACCOUNT_ID:}
    principals:
      insurance-claims-claim-service-task: [SVC_CLAIM]
```

In AWS, `insurance-claims-claim-service-task` is claim-service's ECS task role. For local runs, add the name of your own IAM user, or claim-service's identity will be rejected with 403.

## Sample data

| Policy | Status | Limit | Expiry |
|---|---|---|---|
| POL-1001 | ACTIVE | 50,000 | 2030-12-31 |
| POL-1002 | ACTIVE | 5,000 | 2030-06-30 |
| POL-1003 | LAPSED | 75,000 | 2024-01-31 |

## Configuration

| Property | Env var | Default |
|---|---|---|
| `server.port` | `POLICY_SERVICE_PORT` | 8082 |
| datasource host / port | `POSTGRES_HOST`, `POSTGRES_PORT` | localhost:5432 |
| database / user / password | `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | policies / policies / policies |
| `security.iam.account-id` | `AWS_ACCOUNT_ID` | (empty: all callers rejected) |

## Run

```bash
docker compose up -d postgres
export AWS_ACCOUNT_ID=123456789012
mvn -pl services/policy-service -am package -DskipTests
POSTGRES_HOST=localhost java -jar services/policy-service/target/policy-service-0.1.0-SNAPSHOT.jar
```

No other service needs to be running for policy-service to start. Calls from claim-service need your credentials to be in the mapping above.

## Notes for developers

- The process ends synchronously. Use `executeWithVariablesInReturn()` to read the decision variables.
- `policyActive` is true only when the status is ACTIVE and the expiry date is not in the past.
- To add a rule, insert a gateway and a decision task in `coverage-evaluation.bpmn`, then call the decision delegate with `decision` and `reason` inputs.
- `data.sql` uses `ON CONFLICT DO NOTHING`, so it is safe to run on every start.

See also: [database](../../docs/database.md) · [Camunda](../../docs/camunda.md) · [security](../../docs/security.md)
