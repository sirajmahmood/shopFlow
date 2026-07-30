/**
 * Local development environment.
 *
 * Locally each Spring Boot microservice runs on its own port (e.g. via
 * docker-compose) rather than behind a single Azure API Management gateway,
 * so we configure one base URL per backend service. ApiConfigService reads
 * these values whenever no runtime `window.__env.apiBaseUrl` override is
 * present (see src/app/core/services/api-config.service.ts).
 */
export const environment = {
  production: false,
  /** Unused directly in dev - kept for interface parity with environment.prod.ts. */
  apiBaseUrl: '',
  services: {
    userService: 'http://localhost:8081',
    catalogService: 'http://localhost:8082',
    cartService: 'http://localhost:8083',
    orderService: 'http://localhost:8084',
  },
};
