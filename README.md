# ShopFlow

ShopFlow is a cloud-native e-commerce application: browsing a product
catalog, managing a shopping cart, placing orders, and managing user
accounts, fronted by a single Angular web app and backed by a set of
independently deployable Java microservices running on Azure Container Apps.

## Architecture summary

- **Frontend** - Angular 22 single-page app (`frontend/shopflow-web`), served
  by nginx in production.
- **Backend** - four Spring Boot 4.1 / Java 17 microservices, each owning its
  own bounded context and (implicitly) its own data:
  - `catalog-service` - products, categories, search (port 8081)
  - `cart-service` - shopping cart state (port 8082)
  - `order-service` - checkout, order history, validates JWTs issued by
    `user-service` (port 8083)
  - `user-service` - accounts, auth, issues JWTs (port 8084)
- **Data & caching** - Azure Database for PostgreSQL (per-service schemas/
  databases), Azure Cache for Redis (cart/session state), Azure Blob Storage
  (product images / static assets).
- **Platform** - Azure Container Apps (ACA) hosts all five apps (4 services +
  web) behind an internal ACA ingress; Azure API Management (APIM) handles
  external routing, auth enforcement, and rate limiting; Azure Application
  Gateway (with WAF) is the public entry point.
- **Everything else** - Azure Container Registry (ACR) for images, Azure Key
  Vault for secrets, Log Analytics + Application Insights for
  observability, all provisioned via Terraform.

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the full component
list, request flow, and security model.

## Repository layout

| Path | Description |
|---|---|
| `services/catalog-service/` | Catalog microservice (Java 17, Spring Boot 4.1, Maven, port 8081) |
| `services/cart-service/` | Cart microservice (Java 17, Spring Boot 4.1, Maven, port 8082) |
| `services/order-service/` | Order microservice (Java 17, Spring Boot 4.1, Maven, port 8083) |
| `services/user-service/` | User/auth microservice (Java 17, Spring Boot 4.1, Maven, port 8084) |
| `services/docker-compose.yml` | Local dev stack: all four services + Postgres + Redis |
| `frontend/shopflow-web/` | Angular 22 web app (npm, builds to `dist/`) |
| `infra/terraform/environments/dev` | Root Terraform module for the `dev` environment (staging/prod to follow) |
| `infra/terraform/modules/*` | Reusable Terraform modules (networking, ACA, APIM, Postgres, Redis, storage, etc.) |
| `.github/workflows/` | CI/CD pipelines - see [CI/CD overview](#cicd-overview) below |
| `docs/ARCHITECTURE.md` | Architecture, request flow, and security model |

## Quickstart (local development)

Each service and the frontend can be run individually (see the README in
each service's directory for Maven/npm commands), but the fastest way to get
the whole stack running locally is Docker Compose:

```bash
# from the repo root
cd services
docker compose up --build
```

`services/docker-compose.yml` brings up all four Spring Boot services plus
local Postgres and Redis containers, wired together with the same
environment-variable conventions used in Azure Container Apps (so
`application.yml` / `application-local.yml` in each service should need no
changes to run this way). Once it's up:

- catalog-service: http://localhost:8081/actuator/health
- cart-service: http://localhost:8082/actuator/health
- order-service: http://localhost:8083/actuator/health
- user-service: http://localhost:8084/actuator/health

Run the frontend separately against the compose stack:

```bash
cd frontend/shopflow-web
npm install
npm start   # ng serve, proxies API calls to the local services
```

For provisioning the actual Azure environment (ACA, APIM, App Gateway,
Postgres, Redis, etc.), see
[`infra/terraform/README.md`](infra/terraform/README.md).

## CI/CD overview

Every service and the frontend build, test, and deploy independently via
GitHub Actions, with only the changed paths triggering a rebuild:

| Workflow | Triggers on changes to | What it does |
|---|---|---|
| [`.github/workflows/reusable-java-service.yml`](.github/workflows/reusable-java-service.yml) | *(called by the four service workflows below, not triggered directly)* | Shared `workflow_call` pipeline: `mvn verify` + dependency scan -> build & push Docker image to ACR -> deploy to Azure Container Apps -> smoke test -> rollback on failure |
| [`.github/workflows/catalog-service.yml`](.github/workflows/catalog-service.yml) | `services/catalog-service/**` | Calls the reusable Java workflow for catalog-service |
| [`.github/workflows/cart-service.yml`](.github/workflows/cart-service.yml) | `services/cart-service/**` | Calls the reusable Java workflow for cart-service |
| [`.github/workflows/order-service.yml`](.github/workflows/order-service.yml) | `services/order-service/**` | Calls the reusable Java workflow for order-service |
| [`.github/workflows/user-service.yml`](.github/workflows/user-service.yml) | `services/user-service/**` | Calls the reusable Java workflow for user-service |
| [`.github/workflows/frontend.yml`](.github/workflows/frontend.yml) | `frontend/shopflow-web/**` | Lint, test (headless Chrome), build, containerize, deploy the Angular app |
| [`.github/workflows/terraform.yml`](.github/workflows/terraform.yml) | `infra/terraform/**` | `fmt`/`validate`/`tflint`, PR plan-comment, gated `apply` on `main` |
| [`.github/workflows/pr-checks.yml`](.github/workflows/pr-checks.yml) | any PR | Fast, path-aware build-test-only fan-out for quick reviewer feedback |

Key practices applied throughout:

- **OIDC federated login to Azure** (`azure/login@v2`) - no stored client
  secrets anywhere in GitHub.
- **Path-filtered triggers** - only the service(s)/module(s) that actually
  changed rebuild.
- **Build once, deploy many** - each image is built and pushed to the shared
  ACR exactly once (tagged with the git SHA) and that same image is
  deployed to `dev` -> `staging` -> `prod`, either automatically via branch
  push or manually promoted by SHA via `workflow_dispatch`.
- **Environment-gated deploys** - `staging` and `prod` are GitHub
  Environments with required reviewers; `dev` deploys unattended.
- **Concurrency groups** - per service/environment, so overlapping deploys
  of the same service can't race each other.

Branch strategy: `develop` -> deploys to `staging`, `main` -> deploys to
`prod` (manual approval), any branch can be deployed to any environment via
`workflow_dispatch`.
