# policy-service

Written for: engineers working on coverage decisions and the `coverage-evaluation` workflow.

**Port** 8082 · **Database** PostgreSQL `policies` · **Camunda** yes (`coverage-evaluation`) · **Auth** JWT resource server

## Responsibilities

Answers one question for claim-service: is this claim amount covered by this policy? The answer comes from a Camunda process, so each decision is recorded in the engine's history.

## Packages

```
com.insurance.policy
├── PolicyServiceApplication
├── config/SecurityConfig          stateless resource server, /internal/** needs SCOPE_policies.evaluate
├── api/PolicyInternalController   POST /internal/policies/coverage-evaluations
├── domain/                        Policy entity (status enum), PolicyRepository
└── workflow/                      PolicyLookupDelegate, SetCoverageDecisionDelegate
```

Resources: `application.yml`, `data.sql` (seed policies), `processes/coverage-evaluation.bpmn`.

## REST API

| Method | Path | Scope | Body | Response |
|---|---|---|---|---|
| POST | `/internal/policies/coverage-evaluations` | `policies.evaluate` | `{ "policyNumber": "POL-1001", "claimAmount": 12000 }` | `{ "policyNumber", "decision", "reason", "coverageLimit" }` |

`decision` is `COVERED` or `NOT_COVERED`. `reason` is `WITHIN_LIMIT`, `CLAIM_EXCEEDS_LIMIT` or `POLICY_INACTIVE_OR_NOT_FOUND`.

Every other path is denied.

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
| `jwk-set-uri` | `AUTH_JWK_SET_URI` | http://localhost:8080/oauth2/jwks |

## Run

```bash
docker compose up -d postgres
mvn -pl services/policy-service -am package -DskipTests
POSTGRES_HOST=localhost java -jar services/policy-service/target/policy-service-0.1.0-SNAPSHOT.jar
```

It needs claim-service running for token validation. The JWK Set is fetched on the first request, not at startup.

## Try the endpoint

Get a service token from claim-service's client-credentials grant, then:

```bash
curl -X POST http://localhost:8082/internal/policies/coverage-evaluations \
  -H "Authorization: Bearer $SERVICE_TOKEN" -H "Content-Type: application/json" \
  -d '{"policyNumber":"POL-1001","claimAmount":12000}'
```

## Notes for developers

- The process ends synchronously. Use `executeWithVariablesInReturn()` to read the decision variables.
- `policyActive` is true only when the status is ACTIVE and the expiry date is not in the past.
- To add a rule, insert a gateway and a decision task in `coverage-evaluation.bpmn`, then call the decision delegate with `decision` and `reason` inputs.
- `data.sql` uses `ON CONFLICT DO NOTHING`, so it is safe to run on every start.

See also: [database](../../docs/database.md) · [Camunda](../../docs/camunda.md) · [security](../../docs/security.md)
