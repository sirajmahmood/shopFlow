# ShopFlow Web

Angular 22 frontend for the ShopFlow e-commerce platform. Standalone
components, Signals for state, the new `input()` / `output()` function
APIs, `@if` / `@for` / `@switch` control flow, zoneless change detection,
and Angular Material for UI.

This app is a pure client (SPA) that talks to four Spring Boot
microservices: `user-service` (auth), `catalog-service`, `cart-service`,
and `order-service`. In production those services sit behind Azure API
Management, itself behind Application Gateway. Locally, each service is
called directly on its own port (see docker-compose in the services repo).

## Architecture choices

- **Zoneless change detection.** `app.config.ts` calls
  `provideZonelessChangeDetection()` instead of loading `zone.js`. Every
  component therefore uses `ChangeDetectionStrategy.OnPush` and models
  reactive state with Signals (`signal()`, `computed()`), so Angular knows
  exactly when to re-render without patching async APIs globally. Unit
  tests use the same zoneless TestBed setup (`provideZonelessChangeDetection()`
  in each spec's providers) rather than `zone.js/testing`.
- **Standalone everywhere.** There are no NgModules. Routes lazy-load
  standalone components via `loadComponent`.
- **Feature-folder layout.** `core/` (services, interceptors, guards,
  models), `features/*` (catalog, cart, checkout, orders, auth), `shared/`
  (header, footer, spinner, toast).

## Project layout

```
src/
  app/
    core/
      models/         Product, Category, Cart, Order, User, ... DTOs
      services/        AuthService, ApiConfigService, CatalogService,
                        CartService, OrderService, NotificationService
      interceptors/    authInterceptor (Bearer token), errorInterceptor
      guards/          authGuard (functional CanActivateFn)
    features/
      auth/            login, register (reactive forms)
      catalog/         product-list (pagination + category filter), product-detail
      cart/            cart view/update/remove, driven by CartService signals
      checkout/        places an order from the current cart
      orders/          order-list, order-detail
    shared/
      components/      header (nav + cart badge + auth state), footer,
                        loading-spinner, toast (NotificationService UI)
    app.component.ts    root shell: header + router-outlet + footer + toast
    app.config.ts        provideRouter / provideHttpClient / provideAnimationsAsync
    app.routes.ts         lazy routes, authGuard on /checkout and /orders
  environments/
    environment.ts        local dev - per-service localhost URLs
    environment.prod.ts    prod - apiBaseUrl placeholder '/api' (APIM)
  assets/
    env.template.js       processed by docker-entrypoint.sh via envsubst
    env.js                 committed local-dev default (empty apiBaseUrl)
```

## Local development

Prerequisites: Node.js 22+, npm, and the four backend services running
(e.g. via the repo's root `docker-compose.yml`) on:

| Service | Port |
|---|---|
| user-service | 8081 |
| catalog-service | 8082 |
| cart-service | 8083 |
| order-service | 8084 |

```bash
npm install
npm start            # ng serve, http://localhost:4200
```

`src/environments/environment.ts` points `CatalogService`, `CartService`,
etc. at those localhost ports via `ApiConfigService` (see below), so no
gateway is required locally.

### Running tests

```bash
npm test              # ng test (Karma + Jasmine, watch mode)
npm run test:ci        # single run, headless Chrome
```

Unit tests cover `AuthService`, `CartService` (the cart store), and
`ProductListComponent` (pagination + category filter), using
`HttpClientTestingModule`-style testing providers
(`provideHttpClientTesting()`) to assert the exact requests each service
issues without a live backend.

### Linting

```bash
npm run lint
```

## Building

```bash
npm run build                 # production build -> dist/shopflow-web/browser
npm run build:dev             # development build, unminified, source maps
```

The Angular `application` builder emits the browser bundle under
`dist/shopflow-web/browser` (this is where the Dockerfile copies from).

## Runtime API URL injection (env.js pattern)

The same built container image is promoted across dev, staging, and
production without a rebuild. This works via a small runtime
configuration file loaded before the Angular bundle:

1. **Build time:** `src/assets/env.template.js` (a placeholder template)
   and `src/assets/env.js` (a harmless local-dev default with an empty
   `apiBaseUrl`) are both copied into the Angular build output as static
   assets.
2. **`index.html`** loads `assets/env.js` with a plain synchronous
   `<script>` tag in `<head>`, before Angular's own (deferred) bundle
   scripts, so `window.__env` is populated by the time the app bootstraps.
3. **Container startup:** `docker-entrypoint.sh` runs `envsubst` against
   `assets/env.template.js`, substituting the `API_BASE_URL` environment
   variable supplied to the container (e.g. by the Azure Container Apps
   revision config, set from Terraform/Bicep per environment), and writes
   the result to `assets/env.js`, **overwriting** the build-time default.
4. **`ApiConfigService`** (`src/app/core/services/api-config.service.ts`)
   reads `window.__env.apiBaseUrl` at app startup. If it's set (and isn't
   the raw, unsubstituted `${API_BASE_URL}` placeholder), every service
   call uses that single base URL - in production this is the Azure API
   Management gateway hostname/path that fronts and routes to all four
   backend microservices. If it's empty (as in local dev, where this
   generation step never runs), `ApiConfigService` falls back to the
   per-service `localhost` URLs in `environment.ts`.

This means: build once, run the identical image in dev/staging/prod,
and simply pass a different `API_BASE_URL` container env var per
environment (e.g. `https://api-dev.shopflow.example.com`,
`https://api.shopflow.example.com`).

## Docker

Multi-stage build: a `node:22-alpine` stage runs `npm ci && npm run build`,
then an `nginx:alpine` stage serves the static output.

```bash
docker build -t shopflow-web .

docker run --rm -p 8080:80 \
  -e API_BASE_URL=https://api.shopflow.example.com \
  shopflow-web
```

Then open http://localhost:8080. Omitting `API_BASE_URL` defaults to `/api`
(suitable when Application Gateway/APIM is reverse-proxying `/api/*` on the
same origin as the static site).

`nginx.conf` provides:
- SPA fallback (`try_files ... /index.html`) for Angular client-side routing
- gzip compression
- long-lived, immutable caching for hashed static assets; no-cache for
  `index.html` and `assets/env.js`
- baseline security headers: `X-Content-Type-Options`, `X-Frame-Options`,
  `Referrer-Policy`, `Permissions-Policy`, and a baseline `Content-Security-Policy`
- `GET /health` returning `200 OK`, used by the Azure Container Apps
  liveness/readiness probes

## Deployment notes (Azure Container Apps)

- Build and push the image to Azure Container Registry via the CI/CD
  pipeline (see `.github/workflows` in the repo root).
- Configure the Container App revision with an `API_BASE_URL` environment
  variable per environment, pointing at that environment's APIM gateway.
- Application Gateway / APIM terminates TLS and routes `/` (or a
  configured path) to this Container App, and `/api/*` to the backend
  microservices' APIM gateway (or to this same app's `/api` prefix if
  proxying through nginx - adjust `nginx.conf` if you choose to proxy
  API calls through this container instead of calling APIM directly from
  the browser).
- The `/health` endpoint is wired up as the Container App's probe path.
