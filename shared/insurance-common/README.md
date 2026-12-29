# insurance-common

Written for: engineers adding or consuming shared code across the three services.

A plain jar (no Spring Boot application) that holds code used by more than one service. It is picked up by component scanning (`@SpringBootApplication(scanBasePackages = "com.insurance")`).

## Packages

| Package | Contents | Used by |
|---|---|---|
| `contract` | Request/response records for cross-service calls: `PolicyCoverageRequest`, `PolicyCoverageResponse`, `PaymentRequest`, `PaymentResponse` | claim (client), policy and payment (server) |
| `api` | `ApiError` body and `GlobalExceptionHandler` | all services |
| `exception` | `BusinessException` (→ 422 with a code), `ResourceNotFoundException` (→ 404) | all services |
| `web` | `CorrelationIdFilter`: reads or creates `X-Correlation-Id`, puts it in the logging MDC and the response | all services |
| `security` | `InsuranceJwtAuthenticationConverter`: maps `scope` → `SCOPE_*` and `roles` → authorities | all resource servers |
| `client` | `ServiceTokenProvider`: client-credentials token with caching and refresh | claim-service |
| `process` | `CamundaVariables`: constant names for process variables | claim, policy |

## Error format

Every error response has the same shape:

```json
{ "code": "NOT_FOUND", "message": "Claim not found: CLM-1234ABCD", "correlationId": "…", "timestamp": "…" }
```

| Exception | HTTP | Code |
|---|---|---|
| `ResourceNotFoundException` | 404 | `NOT_FOUND` |
| `BusinessException` | 422 | the exception's code |
| Bean validation failure | 400 | `VALIDATION_FAILED` |
| `RestClientException` (downstream down or failed) | 502 | `DOWNSTREAM_UNAVAILABLE` |

## Adding to the library

1. Put the class in the package that matches its purpose.
2. Keep it free of service-specific beans. Shared classes should depend only on Spring, Jackson and validation APIs.
3. Build with `mvn -pl shared/insurance-common -am install` so the services pick up the change.
4. Adding a field to a contract record is a breaking change for any service that has not been rebuilt, so change both sides in one commit.

## Dependencies

`spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-oauth2-resource-server`. Versions come from the root `pom.xml`.
