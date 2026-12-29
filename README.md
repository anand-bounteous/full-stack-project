# Insurance Claim Management – Sample Full-Stack Monorepo

Written for: engineers new to this repository who need the big picture before opening code.

A sample platform used to validate component discovery, knowledge base, migration analysis and MCP integration. It has a React UI, three Spring Boot 3 services, a shared library, two Camunda 7 workflow engines, MySQL and PostgreSQL, AWS IAM authentication for users and services, and Terraform for AWS.

## Architecture

```
  Browser (React 17, :3000)                      AWS IAM / STS
  signs each request with SigV4  ───────────┐      ▲   ▲
                                            │      │   │ replay signed
                 ┌──────────────────────────▼──────┴───┴────────────┐
                 │ claim-service (:8080)                            │
                 │ • REST API (/api/claims, /api/tasks, /api/me)    │
                 │ • Camunda 7 claim-review                         │
                 │ • MySQL "claims"                                 │
                 └──────────┬───────────────────────────┬───────────┘
          SigV4 (task role) │                           │ SigV4 (task role)
                 ┌──────────▼──────────────┐   ┌────────▼────────────────┐
                 │ policy-service (:8082)  │   │ payment-service (:8083) │
                 │ • Camunda 7             │   │ • plain Spring Boot     │
                 │ • PostgreSQL "policies" │   │ • MySQL "payments"      │
                 └─────────────────────────┘   └─────────────────────────┘
```

| Component | Path | Port | Database | Camunda | Role |
|---|---|---|---|---|---|
| UI | `ui/` | 3000 | – | – | IAM sign-in, submit claims, adjuster tasks |
| claim-service | `services/claim-service` | 8080 | MySQL `claims` | Yes (claim-review) | Main application |
| policy-service | `services/policy-service` | 8082 | PostgreSQL `policies` | Yes (coverage-evaluation) | Coverage decisions |
| payment-service | `services/payment-service` | 8083 | MySQL `payments` | No | Issues payments |
| insurance-common | `shared/insurance-common` | – | – | – | Shared library, SigV4 and IAM verification |
| infrastructure | `infra/terraform` | – | – | – | AWS: VPC, RDS, ECS, IAM, ALB, CloudFront, S3 |

## Repository layout

```
pom.xml                       Maven parent (Spring Boot 3.5.16, Java 17, Camunda 7.24.0, AWS SDK 2.61.8)
docker-compose.yml            MySQL, PostgreSQL and the three services
db/mysql/init/                Creates the payments database and user
shared/insurance-common/      Shared contracts, IAM request signing and verification
services/claim-service/       Main application
services/policy-service/      Coverage service
services/payment-service/     Payment service
ui/                           React UI (Vite)
infra/terraform/              AWS infrastructure as code
docs/                         Security, database, Camunda and infrastructure references
```

## Quick start (local)

Prerequisites: JDK 17, Maven 3.9+, Node 20+, Docker (for databases), and AWS credentials for an IAM user in your account (`aws configure` or environment variables). Services use those credentials to sign calls, and STS verifies them.

```bash
# 1. Databases
docker compose up -d mysql postgres          # MySQL is on host port 3307

# 2. Build
mvn -B -DskipTests package

# 3. Services (separate terminals). AWS_ACCOUNT_ID must be your account.
export AWS_ACCOUNT_ID=123456789012
MYSQL_HOST=localhost MYSQL_PORT=3307 java -jar services/claim-service/target/claim-service-0.1.0-SNAPSHOT.jar
POSTGRES_HOST=localhost java -jar services/policy-service/target/policy-service-0.1.0-SNAPSHOT.jar
MYSQL_HOST=localhost MYSQL_PORT=3307 java -jar services/payment-service/target/payment-service-0.1.0-SNAPSHOT.jar

# 4. UI
cd ui && npm install && npm run dev          # http://localhost:3000
```

Sign in on the UI with an IAM user's access key. The sample users are `alice` (claimant) and `bob` (adjuster), which must exist in your account and be configured in claim-service (see the module READMEs).

Local runs also need your own IAM user name listed in the policy and payment services' `security.iam.principals`, because your local credentials are the caller identity for those calls.

## Deploy to AWS

See [Infrastructure](docs/infrastructure.md). In short: `terraform apply` in `infra/terraform`, push the three images to ECR, upload the UI build to S3, then create access keys for the UI users.

## Claim lifecycle

1. Claimant submits a claim → status `SUBMITTED`.
2. claim-service starts the Camunda `claim-review` process, which calls policy-service.
3. Not covered → `REJECTED` automatically (reason `CLAIM_EXCEEDS_LIMIT` or `POLICY_INACTIVE_OR_NOT_FOUND`).
4. Covered → `UNDER_REVIEW` and a human task appears for adjusters.
5. Adjuster approves → payment-service issues a payment → `PAID`. Adjuster rejects → `REJECTED`.

## Further reading

- [Security](docs/security.md) – IAM request authentication, STS verification, roles, service-to-service trust
- [Database](docs/database.md) – schemas, seed data, isolation requirements
- [Camunda](docs/camunda.md) – processes, delegates, variables, how to extend workflows
- [Infrastructure](docs/infrastructure.md) – what Terraform creates, deploy steps, production gaps
- Module READMEs: [shared library](shared/insurance-common/README.md), [claim-service](services/claim-service/README.md), [policy-service](services/policy-service/README.md), [payment-service](services/payment-service/README.md), [UI](ui/README.md)

## Known limitations (sample only)

- The browser holds long-lived IAM access keys (see [Security](docs/security.md)).
- Principal-to-role mappings are static configuration.
- Live STS verification has not been exercised from this repository; the signing code is verified against AWS's test vector and a cross-check between Java and the browser.
- Terraform is validated but has not been applied.
- Camunda candidate group `adjusters` is recorded on the task but not enforced; access is enforced by the `ROLE_ADJUSTER` check on `/api/tasks`.
