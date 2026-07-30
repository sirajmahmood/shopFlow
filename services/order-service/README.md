# order-service

ShopFlow order placement and order history.

- Java 17, Spring Boot 4.1.0
- Port: **8083**
- Database: PostgreSQL `ordersdb` (Flyway-managed)

## Responsibilities

- Places an order from the caller's current cart (calls cart-service, snapshots
  product name/price into `order_items`, computes `totalAmount`, clears the cart)
- Order history (list, get by id)
- Admin-only order status transitions

## REST API

| Method | Path                          | Auth          | Description                                             |
|--------|--------------------------------|---------------|-----------------------------------------------------------|
| POST   | `/api/v1/orders`               | authenticated | Place an order from the caller's cart                    |
| GET    | `/api/v1/orders`                | authenticated | Paginated list of the caller's orders                    |
| GET    | `/api/v1/orders/{id}`           | authenticated | Get one order (owner or ADMIN; otherwise 404)             |
| PATCH  | `/api/v1/orders/{id}/status`    | ADMIN only    | Transition order status                                   |

Valid status transitions: `PENDING -> CONFIRMED|CANCELLED`,
`CONFIRMED -> SHIPPED|CANCELLED`, `SHIPPED -> DELIVERED`. `DELIVERED` and
`CANCELLED` are terminal. Illegal transitions return `409 Conflict`.

OpenAPI/Swagger UI: `/swagger-ui.html` (docs at `/v3/api-docs`).

Actuator: `/actuator/health` (liveness/readiness probe groups enabled),
`/actuator/info`, `/actuator/prometheus`.

## Authentication: validating user-service's JWTs without a network call

order-service does **not** call user-service to authenticate requests. It
holds the same `JWT_SECRET` env var as user-service and validates the
`Authorization: Bearer <jwt>` header **locally** with its own
`JwtAuthenticationFilter` / `JwtService`
(`src/main/java/com/shopflow/order/security`) — signature check + expiry,
then reads `sub`/`email`/`role` claims straight off the token. This is the
same shared-secret local-validation pattern described in user-service's
README; every ShopFlow service should follow it rather than hitting
user-service synchronously per request.

The validation logic here is a deliberate, minimal duplication of
user-service's `JwtService` (order-service never signs tokens, only verifies
them). **Follow-up:** extract the shared HS256 validation logic (and, longer
term, move to RS256 + a JWKS endpoint exposed by user-service — see
user-service's README) into a small shared library once a second consumer
besides order-service needs it, instead of duplicating per service.

## Order placement flow

1. Read `userId` from the validated JWT (`sub` claim).
2. `GET {CART_SERVICE_URL}/api/v1/carts/{userId}` via a typed `@HttpExchange`
   client (`CartClient`) backed by Spring's `RestClient`, forwarding the
   caller's `Authorization` header so cart-service can independently
   authenticate the call too.
3. Build `OrderItem` rows from the cart contents (product id/name/price are
   **snapshotted** at order time — later catalog price changes don't affect
   existing orders).
4. Compute `totalAmount`, persist the `Order` (`PENDING`).
5. `DELETE {CART_SERVICE_URL}/api/v1/carts/{userId}` to clear the cart. If
   this step fails after the order is already committed, the order still
   stands (logged loudly) rather than being rolled back over a cleanup step.

Both cart-service calls go through `CartServiceGateway`, wrapped with
`spring-retry` (3 attempts, exponential backoff starting at 300ms) for
transient failures. After retries are exhausted:
- Connection refused / timeout / DNS failure -> **503 Service Unavailable**
- cart-service responded with an HTTP error -> **502 Bad Gateway**

Both include a human-readable `message` in the standard error body.

> **Contract note:** `CartResponse`/`CartItemResponse`
> (`src/main/java/com/shopflow/order/dto`) encode order-service's *assumed*
> shape for cart-service's `GET /api/v1/carts/{userId}` response
> (`userId`, `items[{productId, productName, unitPrice, quantity}]`,
> `currency`). Reconcile with cart-service's actual DTOs if they differ.

## Environment variables

| Variable                                 | Profile | Description                                                |
|--------------------------------------------|---------|--------------------------------------------------------------|
| `SPRING_PROFILES_ACTIVE`                  | both    | `local` or `azure`                                          |
| `DB_HOST`, `DB_PORT`, `DB_NAME`           | both    | Postgres connection target (`DB_NAME` defaults `ordersdb`)   |
| `DB_USERNAME`, `DB_PASSWORD`              | local   | Plain Postgres credentials                                   |
| `AZURE_POSTGRES_USERNAME`                 | azure   | Postgres role mapped to the Managed Identity                 |
| `JWT_SECRET`                              | both    | Same HS256 secret as user-service, >= 32 bytes                |
| `CART_SERVICE_URL`                        | both    | Base URL of cart-service, default `http://shopflow-cart`     |
| `APPLICATIONINSIGHTS_CONNECTION_STRING`   | azure   | Azure Monitor / App Insights export                          |

In the `azure` profile, database auth is **passwordless** via
`spring-cloud-azure-starter-jdbc-postgresql` and the Container App's
user-assigned Managed Identity — no `DB_PASSWORD` is used.

## Local development

```bash
# from services/ directory
docker compose up postgres order-service

# or run directly against docker-compose's Postgres:
cd order-service
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Default local env (see `docker-compose.yml`): Postgres on `localhost:5432`,
database `ordersdb`, user `shopflow` / password `shopflow_local_dev`.
`CART_SERVICE_URL` defaults to `http://shopflow-cart-service:8082` in
compose — adjust if cart-service's compose service name/port differs.

## Tests

```bash
mvn test
```

Covers: `OrderServiceTest` (Mockito — order total computation, empty-cart
rejection, ownership checks on `GET /{id}`, status-transition validation,
"order still committed even if cart-clear fails" behavior) and
`OrderControllerTest` (`@WebMvcTest` + MockMvc slice for request/response
mapping and validation).
