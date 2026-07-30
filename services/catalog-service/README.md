# catalog-service

ShopFlow product catalog microservice — categories, products, product images. Java 17 / Spring Boot 4.1.0 (Spring Framework 7).

## Responsibilities

- CRUD for `Category` and `Product` backed by PostgreSQL (`catalogdb`), schema managed by Flyway.
- Paginated product listing with filtering by category and active status.
- Redis-backed read-through caching (Spring Cache abstraction) for product list/detail reads, 5-minute TTL.
- Product image upload to Azure Blob Storage (`product-images` container), storing the resulting URL on `Product.imageUrl`.

## Tech stack

| Concern | Choice |
|---|---|
| Web | Spring MVC (`spring-boot-starter-web`) |
| Persistence | Spring Data JPA + PostgreSQL |
| Migrations | Flyway (`src/main/resources/db/migration`) |
| Caching | Spring Cache + Redis (`RedisCacheManager`) |
| Blob storage | `spring-cloud-azure-starter-storage-blob` (Azure Storage Blob SDK) |
| Docs | springdoc-openapi (Swagger UI) |
| Observability | Spring Boot Actuator + Micrometer Prometheus + Azure Monitor |

## API

Base path: `/api/v1`

### Categories — `/api/v1/categories`

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/categories` | List all categories |
| GET | `/api/v1/categories/{id}` | Get a category |
| POST | `/api/v1/categories` | Create a category |
| PUT | `/api/v1/categories/{id}` | Update a category |
| DELETE | `/api/v1/categories/{id}` | Delete a category |

### Products — `/api/v1/products`

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/products?categoryId=&active=&page=&size=&sort=` | Paginated product list, optional filters |
| GET | `/api/v1/products/{id}` | Get a product |
| POST | `/api/v1/products` | Create a product |
| PUT | `/api/v1/products/{id}` | Update a product |
| DELETE | `/api/v1/products/{id}` | Delete a product |
| POST | `/api/v1/products/{id}/image` (multipart, field `file`) | Upload a product image to Blob Storage, sets `imageUrl` |

### Operational

- Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`
- Health (liveness/readiness probes enabled): `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`
- Info: `/actuator/info`
- Prometheus scrape endpoint: `/actuator/prometheus`

### Error shape

All errors (validation, not-found, unexpected) are returned via `@RestControllerAdvice` as:

```json
{
  "timestamp": "2026-07-30T12:00:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Product with id '999' was not found",
  "path": "/api/v1/products/999"
}
```

## Authentication / authorization note

No authentication or authorization is enforced by this service directly. In this milestone, catalog-service is intended to sit behind Azure API Management (or the internal ACA ingress), which is where auth would be enforced. A future hardening pass should validate a JWT issued by `user-service` (e.g. via a `JwtAuthenticationFilter` / Spring Security resource-server config) for the write endpoints (`POST`/`PUT`/`DELETE`), while keeping reads public or rate-limited at the gateway.

## Configuration / environment variables

Profiles: `local` (docker-compose Postgres/Redis, plain credentials) and `azure` (Azure Container Apps, passwordless / managed identity).

| Variable | Profile | Description |
|---|---|---|
| `DB_HOST` | both | Postgres host |
| `DB_PORT` | both | Postgres port (default 5432) |
| `DB_NAME` | both | Database name (default `catalogdb`) |
| `DB_USERNAME` / `DB_PASSWORD` | local only | Local dev Postgres credentials |
| `REDIS_HOST` | both | Redis host |
| `REDIS_PORT` | both | Redis port (6379 local / 6380 TLS on Azure Cache for Redis) |
| `REDIS_SSL` | both | `true`/`false`, TLS to Redis |
| `REDIS_PASSWORD` | both | Redis auth (Key Vault-sourced in `azure` profile) |
| `AZURE_STORAGE_ACCOUNT_NAME` | both | Storage account name (Azurite account name locally) |
| `AZURE_STORAGE_ACCOUNT_KEY` | local only | Azurite well-known dev key; never used in `azure` profile |
| `AZURE_STORAGE_BLOB_ENDPOINT` | local only | Azurite blob endpoint |
| `APPLICATIONINSIGHTS_CONNECTION_STRING` | azure | Application Insights / Azure Monitor connection string |
| `SPRING_PROFILES_ACTIVE` | both | `local` or `azure` |

In the `azure` profile:
- Postgres auth uses `spring-cloud-azure-starter-jdbc-postgresql` with passwordless Managed Identity auth — no `DB_USERNAME`/`DB_PASSWORD` needed.
- Blob Storage auth uses `DefaultAzureCredential` via `spring-cloud-azure-starter-storage-blob` — no account key needed.

## Running locally

1. From `services/`, start shared infra: `docker compose up -d postgres redis azurite`.
2. Ensure the `catalogdb` database and `catalog_user` role referenced in `docker-compose.yml` exist (the compose Postgres service creates them on first boot).
3. Run the service with the `local` profile:

   ```bash
   cd catalog-service
   mvn spring-boot:run -Dspring-boot.run.profiles=local
   ```

4. Swagger UI: http://localhost:8081/swagger-ui.html
5. Flyway will run `V1__init.sql` and `V2__seed.sql` automatically on startup, creating and seeding `categories`/`products`.

### Running tests

```bash
mvn test
```

## Docker

```bash
docker build -t shopflow/catalog-service:local .
docker run --rm -p 8081:8081 --env-file .env.local shopflow/catalog-service:local
```

The image is a multi-stage build (`maven:3.9-eclipse-temurin-17` → `eclipse-temurin:17-jre-alpine`), runs as a non-root user, and exposes a Docker `HEALTHCHECK` against `/actuator/health`.
