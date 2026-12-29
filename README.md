# Insurance Claim Management – Sample Full-Stack Monorepo

Written for: engineers new to this repository who need the big picture before opening code.

A sample platform used to validate component discovery, knowledge base, migration analysis and MCP integration. It has a React UI, three Spring Boot 3 services, a shared library, two Camunda 7 workflow engines, MySQL and PostgreSQL, and database-backed OAuth 2.0.

## Architecture

```
                 ┌──────────────────────────┐
                 │  ui (React 17, :3000)    │
                 └─────────────┬────────────┘
          OAuth2 (PKCE) + REST │ Bearer JWT
                 ┌─────────────▼────────────┐        ┌──────────────────────────┐
                 │ claim-service (:8080)    │ REST   │ policy-service (:8082)   │
                 │ • REST API               │───────▶│ • Camunda 7 engine       │
                 │ • Camunda 7 claim-review │ client │ • PostgreSQL "policies"  │
                 │ • OAuth2 auth server     │ creds  └──────────────────────────┘
                 │ • MySQL "claims"         │ REST   ┌──────────────────────────┐
                 │                          │───────▶│ payment-service (:8083)  │
                 └──────────────────────────┘ client │ • plain Spring Boot      │
                                                     │ • MySQL "payments"       │
                                                     └──────────────────────────┘
```

| Component | Path | Port | Database | Camunda | Role |
|---|---|---|---|---|---|
| UI | `ui/` | 3000 | – | – | Sign-in, submit claims, adjuster tasks |
| claim-service | `services/claim-service` | 8080 | MySQL `claims` | Yes (claim-review) | Main app, auth server |
| policy-service | `services/policy-service` | 8082 | PostgreSQL `policies` | Yes (coverage-evaluation) | Coverage decisions |
| payment-service | `services/payment-service` | 8083 | MySQL `payments` | No | Issues payments |
| insurance-common | `shared/insurance-common` | – | – | – | Shared library |

## Repository layout

```
pom.xml                       Maven parent (Spring Boot 3.5.16, Java 17, Camunda 7.24.0)
docker-compose.yml            MySQL, PostgreSQL and the three services
db/mysql/init/                Creates the payments database and user
shared/insurance-common/      Shared contracts and utilities
services/claim-service/       Main application
services/policy-service/      Coverage service
services/payment-service/     Payment service
ui/                           React UI (Vite)
docs/                         Security, database and Camunda references
```

## Quick start

Prerequisites: JDK 17, Maven 3.9+, Node 20+, Docker (for databases).

```bash
# 1. Databases and services (MySQL is mapped to host port 3307)
docker compose up -d mysql postgres

# 2. Build backend
mvn -B -DskipTests package

# 3. Run services (separate terminals, or use docker compose up --build)
MYSQL_HOST=localhost MYSQL_PORT=3307 java -jar services/claim-service/target/claim-service-0.1.0-SNAPSHOT.jar
POSTGRES_HOST=localhost java -jar services/policy-service/target/policy-service-0.1.0-SNAPSHOT.jar
MYSQL_HOST=localhost MYSQL_PORT=3307 java -jar services/payment-service/target/payment-service-0.1.0-SNAPSHOT.jar

# 4. UI
cd ui && npm install && npm run dev      # http://localhost:3000
```

Demo accounts: `alice` (claimant) and `bob` (adjuster), both with password `password`.

Sample policies: `POL-1001` (active, limit 50,000), `POL-1002` (active, limit 5,000), `POL-1003` (lapsed).

## Claim lifecycle

1. Claimant submits a claim → status `SUBMITTED`.
2. claim-service starts the Camunda `claim-review` process, which calls policy-service.
3. Not covered → `REJECTED` automatically (reason `CLAIM_EXCEEDS_LIMIT` or `POLICY_INACTIVE_OR_NOT_FOUND`).
4. Covered → `UNDER_REVIEW` and a human task appears for adjusters.
5. Adjuster approves → payment-service issues a payment → `PAID`. Adjuster rejects → `REJECTED`.

## Further reading

- [Security](docs/security.md) – authorization server, tokens, roles, service-to-service trust
- [Database](docs/database.md) – schemas, seed data, isolation requirements
- [Camunda](docs/camunda.md) – processes, delegates, variables, how to extend workflows
- Module READMEs: [shared library](shared/insurance-common/README.md), [claim-service](services/claim-service/README.md), [policy-service](services/policy-service/README.md), [payment-service](services/payment-service/README.md), [UI](ui/README.md)

## Known limitations (sample only)

- Demo passwords and the `claim-service` client secret are hard-coded defaults.
- The RSA signing key is generated at startup, so tokens are invalid after a restart.
- Seeded OAuth clients are not updated if their settings change later.
- Camunda candidate group `adjusters` is recorded on the task but not enforced; access is enforced by the `ROLE_ADJUSTER` check on `/api/tasks`.
