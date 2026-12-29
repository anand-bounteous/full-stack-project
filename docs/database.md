# Database

Written for: engineers who need to know where data lives, how schemas are created, and what must be configured.

## Overview

| Database | Engine | Owner | Contents |
|---|---|---|---|
| `claims` | MySQL 8.4 | claim-service | Claims, OAuth 2.0 tables, demo users, Camunda engine tables |
| `payments` | MySQL 8.4 | payment-service | Payments |
| `policies` | PostgreSQL 16 | policy-service | Policies, Camunda engine tables |

Each service owns its database. No service reads another service's tables; they communicate over REST.

## Local setup

`docker-compose.yml` starts one MySQL 8.4 container and one PostgreSQL 16 container.

- MySQL root password `root`; `claims` database and user `claims`/`claims`.
- `db/mysql/init/01-payments-database.sql` runs on first start and creates the `payments` database and user `payments`/`payments`.
- MySQL is mapped to host port **3307** (not 3306) because a MySQL server is often already running on the host.
- PostgreSQL database `policies`, user `policies`/`policies`, host port 5432.

Init scripts run only when the data volume is empty. To re-run them, remove the volume with `docker compose down -v`.

## MySQL `claims` (claim-service)

Connection options in the JDBC URL:
`preserveInstants=true&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` so instants round-trip correctly.

The MySQL server must use **READ COMMITTED** isolation. Camunda refuses to start otherwise (`ENGINE-12019`). The compose file sets `--transaction-isolation=READ-COMMITTED`.

### Application tables

| Table | Created by | Purpose |
|---|---|---|
| `claims` | Hibernate (`ddl-auto: update`) | One row per claim: number, policy, claimant, amount, status, coverage reason, payment reference, process instance id |

Status values are `SUBMITTED`, `UNDER_REVIEW`, `REJECTED`, `PAID`.

### OAuth 2.0 and user tables

Created by `src/main/resources/schema.sql` on startup (`spring.sql.init.mode=always`, `CREATE TABLE IF NOT EXISTS`).

| Table | Purpose |
|---|---|
| `oauth2_registered_client` | Registered clients (`claims-ui`, `claim-service`) |
| `oauth2_authorization` | Issued authorization codes, access and refresh tokens |
| `oauth2_authorization_consent` | Consent records (not used: consent is disabled) |
| `users` | Login accounts (Spring Security JDBC schema) |
| `authorities` | Roles per user (e.g. `ROLE_ADJUSTER`) |

The OAuth tables are adapted from Spring Authorization Server's official schema. Large `varchar` columns are `TEXT` to stay within MySQL's row-size limit.

### Camunda tables

Camunda creates its `ACT_*` tables automatically on first start (`camunda.bpm.database.schema-update: true`). They hold running and historic process data for `claim-review`.

## MySQL `payments` (payment-service)

| Table | Created by | Purpose |
|---|---|---|
| `payments` | Hibernate (`ddl-auto: update`) | One row per claim payment |

`claim_number` is unique, so a retried payment request for the same claim returns the original payment (idempotency).

## PostgreSQL `policies` (policy-service)

| Table | Created by | Purpose |
|---|---|---|
| `policies` | Hibernate (`ddl-auto: update`) | Policy number, holder, status (`ACTIVE`, `LAPSED`, `CANCELLED`), coverage limit, expiry date |
| `ACT_*` | Camunda | Engine tables for `coverage-evaluation` |

Seed data is in `src/main/resources/data.sql`, using `ON CONFLICT (policy_number) DO NOTHING` so restarts are safe. It runs after Hibernate creates the table (`defer-datasource-initialization: true`).

| Policy | Holder | Status | Limit | Expiry |
|---|---|---|---|---|
| POL-1001 | Asha Verma | ACTIVE | 50,000.00 | 2030-12-31 |
| POL-1002 | Ravi Shankar | ACTIVE | 5,000.00 | 2030-06-30 |
| POL-1003 | Meera Iyer | LAPSED | 75,000.00 | 2024-01-31 |

## Schema management

- Application tables use Hibernate `ddl-auto: update`. This is fine for a sample; use Flyway or Liquibase for real migrations.
- OAuth and user tables use `schema.sql` with `IF NOT EXISTS`.
- Camunda manages its own schema.

## Configuration reference

| Setting | claim-service | policy-service | payment-service |
|---|---|---|---|
| Host env | `MYSQL_HOST` / `MYSQL_PORT` | `POSTGRES_HOST` / `POSTGRES_PORT` | `MYSQL_HOST` / `MYSQL_PORT` |
| Database / user env | `CLAIMS_DB_USER` / `CLAIMS_DB_PASSWORD` | `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | `PAYMENTS_DB_USER` / `PAYMENTS_DB_PASSWORD` |
| Default port | 3306 | 5432 | 3306 |
