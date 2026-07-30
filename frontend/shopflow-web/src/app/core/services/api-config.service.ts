import { Injectable } from '@angular/core';
import { environment } from '../../../environments/environment';

declare global {
  interface Window {
    __env?: {
      apiBaseUrl?: string;
    };
  }
}

/**
 * Resolves the base URL(s) used to call ShopFlow's backend microservices.
 *
 * Resolution order:
 *  1. Runtime override - `window.__env.apiBaseUrl`, populated by assets/env.js.
 *     In containers this file is regenerated at startup (see
 *     docker-entrypoint.sh) from the API_BASE_URL container env var, so the
 *     SAME built image can be promoted across dev/staging/prod without a
 *     rebuild. In production this base URL points at Azure API Management,
 *     which fronts (and routes to) all four backend services.
 *  2. Build-time fallback - per-service URLs from src/environments/*.ts,
 *     used for local `ng serve` development where each Spring Boot service
 *     runs on its own localhost port with no gateway in front of it.
 */
@Injectable({ providedIn: 'root' })
export class ApiConfigService {
  private readonly runtimeApiBaseUrl = this.resolveRuntimeBaseUrl();

  get userServiceUrl(): string {
    return this.runtimeApiBaseUrl ?? environment.services.userService;
  }

  get catalogServiceUrl(): string {
    return this.runtimeApiBaseUrl ?? environment.services.catalogService;
  }

  get cartServiceUrl(): string {
    return this.runtimeApiBaseUrl ?? environment.services.cartService;
  }

  get orderServiceUrl(): string {
    return this.runtimeApiBaseUrl ?? environment.services.orderService;
  }

  private resolveRuntimeBaseUrl(): string | null {
    if (typeof window === 'undefined') {
      return null;
    }
    const injected = window.__env?.apiBaseUrl?.trim();
    // Guard against env.js not having been processed by envsubst yet
    // (e.g. the raw '${API_BASE_URL}' placeholder leaking through).
    if (!injected || injected.length === 0 || injected.startsWith('${')) {
      return null;
    }
    return injected;
  }
}
