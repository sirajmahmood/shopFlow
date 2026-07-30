# user-service

ShopFlow user accounts and authentication. Issues and validates JWTs used by
every other ShopFlow service.

- Java 17, Spring Boot 4.1.0
- Port: **8084**
- Database: PostgreSQL `usersdb` (Flyway-managed)

## Responsibilities

- User registration and login (BCrypt password hashing)
- Access token (JWT, HS256, 60 min default) + refresh token (opaque, hashed
  at rest, 30 days default, rotated on use) issuance
- Self-service profile read/update
- Admin lookup of any user by id

## REST API

| Method | Path                      | Auth           | Description                                   |
|--------|---------------------------|----------------|------------------------------------------------|
| POST   | `/api/v1/auth/register`   | public         | Create a CUSTOMER account, returns tokens      |
| POST   | `/api/v1/auth/login`      | public         | Authenticate, returns access + refresh tokens  |
| POST   | `/api/v1/auth/refresh`    | public         | Exchange a refresh token for a new token pair  |
| GET    | `/api/v1/users/me`        | authenticated  | Current user's profile                         |
| PATCH  | `/api/v1/users/me`        | authenticated  | Update own `fullName` and/or `password`        |
| GET    | `/api/v1/users/{id}`      | ADMIN only     | Look up any user by id                         |

OpenAPI/Swagger UI: `/swagger-ui.html` (docs at `/v3/api-docs`).

Actuator: `/actuator/health` (liveness/readiness probe groups enabled),
`/actuator/info`, `/actuator/prometheus`.

## How other services authenticate requests (no network round-trip)

`user-service` signs access tokens with **HS256** using a secret shared via
the `JWT_SECRET` environment variable (sourced from Azure Key Vault in the
`azure` profile). Any service that also holds `JWT_SECRET` — e.g.
`order-service` — can **validate the JWT's signature and claims locally**
using the exact same secret, entirely in-process, with no call back to
`user-service`. This is the pattern order-service's `JwtAuthenticationFilter`
uses (see `order-service/src/main/java/com/shopflow/order/security`).

Token claims: `sub` (user id), `email`, `role` (`CUSTOMER`/`ADMIN`), `iat`,
`exp`.

**Production hardening note:** HS256 means the same symmetric secret must be
distributed to every service that validates tokens, which is a broader blast
radius than ideal. A follow-up hardening pass should move to **RS256**, with
`user-service` holding the private key and exposing a public **JWKS**
endpoint (e.g. `/.well-known/jwks.json`) so other services fetch/cache the
public key and verify signatures without ever seeing a secret capable of
*minting* tokens.

## Environment variables

| Variable                                 | Profile | Description                                             |
|-------------------------------------------|---------|-----------------------------------------------------------|
| `SPRING_PROFILES_ACTIVE`                  | both    | `local` or `azure`                                       |
| `DB_HOST`, `DB_PORT`, `DB_NAME`           | both    | Postgres connection target (`DB_NAME` defaults `usersdb`) |
| `DB_USERNAME`, `DB_PASSWORD`              | local   | Plain Postgres credentials                                |
| `AZURE_POSTGRES_USERNAME`                 | azure   | Postgres role mapped to the Managed Identity              |
| `JWT_SECRET`                              | both    | HS256 signing secret, >= 32 bytes (from Key Vault on Azure) |
| `JWT_ACCESS_TOKEN_TTL_MINUTES`            | both    | Default `60`                                              |
| `JWT_REFRESH_TOKEN_TTL_DAYS`              | both    | Default `30`                                               |
| `APPLICATIONINSIGHTS_CONNECTION_STRING`   | azure   | Azure Monitor / App Insights export                       |

In the `azure` profile, database auth is **passwordless** via
`spring-cloud-azure-starter-jdbc-postgresql` and the Container App's
user-assigned Managed Identity — no `DB_PASSWORD` is used.

## Local development

```bash
# from services/ directory
docker compose up postgres user-service

# or run directly against docker-compose's Postgres:
cd user-service
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Default local env (see `docker-compose.yml`): Postgres on `localhost:5432`,
database `usersdb`, user `shopflow` / password `shopflow_local_dev`.

## Tests

```bash
mvn test
```

Covers: `AuthServiceTest` (Mockito, register/login/refresh logic),
`AuthControllerTest` (`@WebMvcTest` + MockMvc slice), `JwtServiceTest`
(token generation/validation, tampering/expiry rejection), and
`PasswordHashingTest` (BCrypt salting/verification).
