# payment-service

Written for: engineers working on payments. This is the service in the platform that does not use a workflow engine.

**Port** 8083 · **Database** MySQL `payments` · **Camunda** no · **Auth** JWT resource server

## Responsibilities

Records a payment for an approved claim and returns a reference. Repeated requests for the same claim return the same payment.

## Packages

```
com.insurance.payments
├── PaymentServiceApplication
├── config/SecurityConfig          stateless; /internal/** needs SCOPE_payments.create
├── api/PaymentInternalController  POST /internal/payments
├── service/PaymentService         idempotent issue()
└── domain/                        Payment entity, PaymentRepository
```

## REST API

| Method | Path | Scope | Body | Response |
|---|---|---|---|---|
| POST | `/internal/payments` | `payments.create` | `{ "claimNumber", "amount", "payeeName" }` | `{ "paymentReference", "claimNumber", "amount", "status" }` |

- `amount` must be at least 0.01.
- Status is `COMPLETED` for every new payment.
- Idempotency: `claim_number` is unique. A second request for the same claim returns the stored payment and does not create a new one.

## Configuration

| Property | Env var | Default |
|---|---|---|
| `server.port` | `PAYMENT_SERVICE_PORT` | 8083 |
| datasource host / port | `MYSQL_HOST`, `MYSQL_PORT` | localhost:3306 |
| database user / password | `PAYMENTS_DB_USER`, `PAYMENTS_DB_PASSWORD` | payments / payments |
| `jwk-set-uri` | `AUTH_JWK_SET_URI` | http://localhost:8080/oauth2/jwks |

The database name `payments` is fixed in the JDBC URL.

## Run

```bash
docker compose up -d mysql
mvn -pl services/payment-service -am package -DskipTests
MYSQL_HOST=localhost MYSQL_PORT=3307 java -jar services/payment-service/target/payment-service-0.1.0-SNAPSHOT.jar
```

The `payments` table is created by Hibernate on first start.

## Notes for developers

- Payments are simulated. No bank or payment gateway is called. Replace `PaymentService.issue` to integrate one.
- The workflow calls this service from `IssuePaymentDelegate` in claim-service. A failure there rolls back the claim's transaction.

See also: [database](../../docs/database.md) · [security](../../docs/security.md)
