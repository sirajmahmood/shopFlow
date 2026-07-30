# cart-service

ShopFlow shopping cart microservice — entirely Redis-backed, no relational database. Java 17 / Spring Boot 4.1.0 (Spring Framework 7).

## Responsibilities

- Owns the shopping cart for a `userId` (authenticated) or guest `sessionId` — the `cartId` path segment is treated opaquely.
- Stores `Cart` (list of `CartItem`: productId, quantity, unitPriceSnapshot, currency) as a Redis hash via Spring Data Redis `@RedisHash`, with a sliding 7-day TTL refreshed on every mutation.
- When adding an item, validates the product exists (and is active) and fetches its current price from **catalog-service** via a typed HTTP client, snapshotting the price onto the cart item at add-time.

## Tech stack

| Concern | Choice |
|---|---|
| Web | Spring MVC (`spring-boot-starter-web`) |
| Storage | Spring Data Redis, `@RedisHash` + `CrudRepository` |
| Outbound HTTP | Spring's declarative `@HttpExchange` + `RestClient` (not Feign) |
| Resilience | `spring-retry` (`@Retryable`/`@Recover`) around the catalog-service call |
| Docs | springdoc-openapi (Swagger UI) |
| Observability | Spring Boot Actuator + Micrometer Prometheus + Azure Monitor |

## API

Base path: `/api/v1/carts/{cartId}`

| Method | Path | Description |
|---|---|---|
| GET | `/api/v1/carts/{cartId}` | Get the cart (returns an empty, non-persisted cart if none exists yet) |
| POST | `/api/v1/carts/{cartId}/items` | Add an item — body `{ "productId": 10, "quantity": 2 }`; creates the cart if needed |
| PUT | `/api/v1/carts/{cartId}/items/{productId}` | Update an item's quantity — body `{ "quantity": 3 }` |
| DELETE | `/api/v1/carts/{cartId}/items/{productId}` | Remove a single item |
| DELETE | `/api/v1/carts/{cartId}` | Clear (delete) the entire cart |

### Operational

- Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`
- Health (liveness/readiness probes enabled): `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`
- Info: `/actuator/info`
- Prometheus scrape endpoint: `/actuator/prometheus`

### Error shape

```json
{
  "timestamp": "2026-07-30T12:00:00Z",
  "status": 503,
  "error": "Service Unavailable",
  "message": "catalog-service is currently unreachable, please retry shortly: ...",
  "path": "/api/v1/carts/guest-123/items"
}
```

- `404` — cart or product not found (`CartNotFoundException`, `ProductNotFoundException`, including when catalog-service reports the product doesn't exist).
- `503` — catalog-service is unreachable or unhealthy after retries (`CatalogServiceUnavailableException`).
- `400` — request validation failures (e.g. `quantity < 1`).

## Downstream call to catalog-service

`CatalogServiceClient` (an `@HttpExchange` interface, `com.shopflow.cart.client`) is proxied via `HttpServiceProxyFactory` over a `RestClient` configured in `RestClientConfig`. `CatalogClientService` wraps the call with:

- `@Retryable` on `ResourceAccessException` (connect/read timeouts, connection refused) and `HttpServerErrorException` (5xx) — default 3 attempts, 200ms initial backoff, x2 multiplier (configurable).
- A `404` from catalog-service is translated to `ProductNotFoundException` (not retried).
- Exhausted retries are translated to `CatalogServiceUnavailableException`, which the `@RestControllerAdvice` maps to HTTP `503` with a clear message — the caller (frontend/order-service) can safely retry.

## Authentication / authorization note

No authentication or authorization is enforced by this service directly — as with catalog-service, this is expected to sit behind Azure API Management / the ACA ingress, or validate a `user-service`-issued JWT in a future hardening pass. `cartId` should be derived from a verified JWT claim (for authenticated users) or a signed guest-session cookie once that hardening pass lands; today the caller supplies it directly.

## Configuration / environment variables

Profiles: `local` (docker-compose Redis) and `azure` (Azure Container Apps, managed identity for Redis auth where supported).

| Variable | Profile | Description |
|---|---|---|
| `CATALOG_SERVICE_URL` | both | Base URL of catalog-service. Defaults to `http://shopflow-catalog` (ACA internal DNS) in the `azure` profile, `http://localhost:8081` in `local` |
| `REDIS_HOST` | both | Redis host |
| `REDIS_PORT` | both | Redis port (6379 local / 6380 TLS on Azure Cache for Redis) |
| `REDIS_SSL` | both | `true`/`false`, TLS to Redis |
| `REDIS_PASSWORD` | both | Redis auth (Key Vault-sourced in `azure` profile) |
| `APPLICATIONINSIGHTS_CONNECTION_STRING` | azure | Application Insights / Azure Monitor connection string |
| `SPRING_PROFILES_ACTIVE` | both | `local` or `azure` |

Other tunables (see `application.yml` under `cart.*`): `cart.ttl-days` (default 7), `cart.catalog-service.connect-timeout-ms`, `cart.catalog-service.read-timeout-ms`, `cart.catalog-service.retry.*`.

## Running locally

1. From `services/`, start shared infra: `docker compose up -d redis`.
2. Run catalog-service locally too (cart-service calls it to price/validate products): see `../catalog-service/README.md`.
3. Run cart-service with the `local` profile:

   ```bash
   cd cart-service
   mvn spring-boot:run -Dspring-boot.run.profiles=local
   ```

4. Swagger UI: http://localhost:8082/swagger-ui.html

### Running tests

```bash
mvn test
```

## Docker

```bash
docker build -t shopflow/cart-service:local .
docker run --rm -p 8082:8082 --env-file .env.local shopflow/cart-service:local
```

Multi-stage build (`maven:3.9-eclipse-temurin-17` → `eclipse-temurin:17-jre-alpine`), runs as a non-root user, and exposes a Docker `HEALTHCHECK` against `/actuator/health`.
