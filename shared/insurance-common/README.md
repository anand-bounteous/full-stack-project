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
| `security` | IAM request authentication: `SigV4` (signer), `IamRequestSigner` (builds `X-Iam-Auth`), `IamRequestVerifier` (replays to STS), `IamAuthenticationFilter`, `IamSecurityProperties` (`security.iam.*`), `IamCallerIdentity` (ARN parsing) | all services |
| `process` | `CamundaVariables`: constant names for process variables | claim, policy |

## IAM request authentication

- **Signing** (`IamRequestSigner`): builds a SigV4-signed `sts:GetCallerIdentity` request with the credentials from the AWS default chain and encodes it as the `X-Iam-Auth` header. Used by claim-service for calls to policy and payment, and by the UI for every request (the UI has its own copy in `ui/src/iam.js`).
- **Verification** (`IamRequestVerifier`): decodes the header, rejects signatures older than 5 minutes, replays the request to `sts.amazonaws.com`, and reads the caller ARN from the response. Results are cached for 60 seconds.
- **Filter** (`IamAuthenticationFilter`): checks the account (`security.iam.account-id`), maps the principal name to authorities (`security.iam.principals`), and sets the Spring Security context. It is deliberately not a `@Component`: each service adds it to its own security chain.

If you change the envelope format, change `IamRequestSigner.java`, `ui/src/iam.js` and `IamRequestVerifier.java` together, and rerun `SigV4Test`.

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

Security failures (missing or invalid `X-Iam-Auth`, or a principal that is not allowed) are returned by the filter and the security chain as 401 or 403.

## Tests

```bash
cd shared/insurance-common && mvn test
```

`SigV4Test` checks the signer against AWS's published `get-vanilla` test vector, and checks the envelope produced by `IamRequestSigner`.

## Adding to the library

1. Put the class in the package that matches its purpose.
2. Keep it free of service-specific beans.
3. Build with `mvn -pl shared/insurance-common -am install` so the services pick up the change.
4. Adding a field to a contract record is a breaking change for any service that has not been rebuilt, so change both sides in one commit.

## Dependencies

`spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-security`, `software.amazon.awssdk:auth` (default credential chain). Versions come from the root `pom.xml`.
