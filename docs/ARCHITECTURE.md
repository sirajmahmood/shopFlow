# ShopFlow Architecture

## Components

| Component | Type | Notes |
|---|---|---|
| `shopflow-web` | Angular 22 SPA, nginx | Public UI, `ca-shopflow-web-<env>` |
| `catalog-service` | Spring Boot 4.1 / Java 17 | Products & categories, `ca-shopflow-catalog-<env>`, port 8081 |
| `cart-service` | Spring Boot 4.1 / Java 17 | Shopping cart state, `ca-shopflow-cart-<env>`, port 8082 |
| `order-service` | Spring Boot 4.1 / Java 17 | Checkout & order history, `ca-shopflow-order-<env>`, port 8083 |
| `user-service` | Spring Boot 4.1 / Java 17 | Accounts, auth, JWT issuance, `ca-shopflow-user-<env>`, port 8084 |
| Azure Database for PostgreSQL | Data store | Per-service database(s); private endpoint only |
| Azure Cache for Redis | Cache | Cart/session state; private endpoint only |
| Azure Blob Storage | Object storage | Product images/static assets; private endpoint only |
| Azure Container Registry (ACR) | `acrshopflowdev` etc. | Single shared registry all environments pull from |
| Azure Container Apps Environment | `cae-shopflow-dev` etc. | Hosts all 5 Container Apps, internal ingress + Log Analytics-backed |
| Azure API Management (APIM) | Gateway | Internal-facing; auth/JWT validation, rate limiting, routing to ACA |
| Azure Application Gateway | Edge, WAF | Public entry point, TLS termination, WAF rules |
| Azure Key Vault | Secrets | Connection strings, signing keys - referenced via managed identity, never in app config |
| Log Analytics workspace + Application Insights | Observability | Centralized logs/metrics/traces for all Container Apps |

Resource naming follows `shopflow-<env>-<thing>` (or the Azure-imposed
equivalent, e.g. `rg-shopflow-dev`, `ca-shopflow-catalog-dev`); see
`infra/terraform/` for the exact Terraform resource definitions.

## Request flow

```
                       (public)                (internal)                (internal, ACA env)
   Client  ────HTTPS───▶  Application   ────▶  API Management  ────▶  ACA internal ingress  ────▶  microservice
                          Gateway (WAF)         (auth, rate                                          │
                                                  limiting,                                            ├──▶ PostgreSQL (private endpoint)
                                                  routing)                                             ├──▶ Redis (private endpoint)
                                                                                                         └──▶ Blob Storage (private endpoint)
```

Or, as a mermaid diagram:

```mermaid
flowchart LR
    Client([Client / Browser])
    AGW[["Application Gateway<br/>(WAF, public IP, TLS termination)"]]
    APIM[["API Management<br/>(internal, JWT validation,<br/>rate limiting, routing)"]]
    ACA{{"ACA Environment<br/>(internal ingress)"}}
    WEB["shopflow-web<br/>(Angular / nginx)"]
    CAT["catalog-service"]
    CART["cart-service"]
    ORD["order-service"]
    USR["user-service"]
    PG[(PostgreSQL)]
    REDIS[(Redis)]
    BLOB[(Blob Storage)]
    KV[["Key Vault"]]
    LA[["Log Analytics /<br/>App Insights"]]

    Client -->|HTTPS| AGW
    AGW --> APIM
    APIM --> ACA
    ACA --> WEB
    ACA --> CAT
    ACA --> CART
    ACA --> ORD
    ACA --> USR

    CAT --> PG
    CAT --> BLOB
    CART --> REDIS
    ORD --> PG
    USR --> PG

    CAT -. managed identity .-> KV
    CART -. managed identity .-> KV
    ORD -. managed identity .-> KV
    USR -. managed identity .-> KV

    CAT -. logs/metrics .-> LA
    CART -. logs/metrics .-> LA
    ORD -. logs/metrics .-> LA
    USR -. logs/metrics .-> LA
    WEB -. logs/metrics .-> LA
```

1. The client hits the public Application Gateway (WAF-protected, the only
   internet-facing entry point besides the frontend's own static assets).
2. Application Gateway forwards to APIM, which is deployed with internal
   (VNet) visibility only. APIM validates JWTs on protected routes, applies
   rate limiting, and routes each path prefix to the corresponding backend
   (`/catalog/*` -> catalog-service, `/cart/*` -> cart-service, etc.).
3. APIM calls into the ACA Environment's internal ingress, which routes to
   the target Container App.
4. Each microservice talks to its own private-endpoint-only PostgreSQL
   database/schema, and to Redis (cart-service) or Blob Storage
   (catalog-service, for product images) as needed - never over the public
   internet.

## Security model

- **Managed identities everywhere.** Each Container App uses a user-assigned
  or system-assigned managed identity to authenticate to Key Vault (secrets/
  connection strings), ACR (pulling its own image), and Azure AD - no
  connection strings or credentials are stored in app config or environment
  variables in plaintext.
- **Private networking.** PostgreSQL, Redis, and Blob Storage are all
  deployed with public network access disabled and reached only via private
  endpoints inside the ShopFlow VNet. The ACA Environment itself uses
  internal-only ingress; APIM is the only component allowed to call
  services directly, and Application Gateway is the only component exposed
  to the public internet.
- **No public DB/cache/storage endpoints.** There is no scenario in which a
  client, or even an internet-facing component other than Application
  Gateway, can reach Postgres, Redis, or Blob Storage directly.
- **JWT-based auth, issued once, validated locally.** `user-service` is the
  sole issuer of JWTs (on login/refresh). Other services, notably
  `order-service`, validate the JWT signature and claims locally (using a
  shared signing key / JWKS endpoint pulled from Key Vault) rather than
  calling back into `user-service` on every request - this keeps
  service-to-service calls fast and avoids a synchronous dependency on
  `user-service` being up for every order operation. APIM performs a first
  pass of JWT validation at the edge as defense in depth; services still
  validate independently rather than trusting APIM's header alone.
- **Secrets management.** All secrets (DB credentials, Redis keys, JWT
  signing keys, storage account keys where unavoidable) live in Azure Key
  Vault, referenced by the Container Apps' secret references backed by
  managed identity - never as GitHub Actions secrets or committed config
  (GitHub secrets are reserved for the Azure OIDC app registration IDs
  used purely to authenticate CI/CD, not application secrets).

## CI/CD flow

See the top-level [`README.md`](../README.md#cicd-overview) for the full
workflow table. Summary:

- **Path-filtered builds.** Each service/frontend/infra area only builds
  when its own paths change (`services/catalog-service/**`,
  `frontend/shopflow-web/**`, `infra/terraform/**`, etc.), keeping CI fast
  and avoiding unrelated rebuilds.
- **OIDC to Azure.** All Azure authentication (`azure/login@v2`, and the
  `azurerm` Terraform provider via `ARM_USE_OIDC`) uses GitHub's OIDC token
  exchanged for a short-lived Azure AD token through a federated identity
  credential - there are no stored client secrets or passwords in GitHub at
  any point.
- **Build once, deploy many.** Each service/image is built and pushed to the
  shared ACR exactly once per commit, tagged with the git SHA. That same
  image is what gets deployed to `dev`, `staging`, and `prod` - either
  automatically as commits land on `develop` (-> staging) and `main` (->
  prod), or manually promoted by SHA via `workflow_dispatch` without
  rebuilding, so what was tested in staging is byte-for-byte what reaches
  prod.
- **Environment promotion & approvals.** `staging` and `prod` are modeled as
  GitHub Environments with required reviewers, so promotion past `dev` needs
  a human approval; `dev` deploys unattended for fast iteration.
- **Concurrency control.** Per-service, per-environment concurrency groups
  ensure two deploys of the same service/environment can never race; PR
  build-test runs are cancellable, deploy runs are not.
