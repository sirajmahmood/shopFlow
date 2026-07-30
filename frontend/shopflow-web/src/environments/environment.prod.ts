/**
 * Production build-time environment.
 *
 * `apiBaseUrl` is a placeholder ('/api') routed by Azure API Management
 * behind Application Gateway, which fronts all four backend microservices
 * under one path-based gateway. This value is only a fallback: the actual
 * base URL used at runtime is normally supplied via the container's
 * API_BASE_URL environment variable, injected into assets/env.js by
 * docker-entrypoint.sh at container startup (see README.md - "Runtime API
 * URL injection"). This lets one built image be promoted across
 * dev/staging/prod without rebuilding.
 */
export const environment = {
  production: true,
  apiBaseUrl: '/api',
  services: {
    userService: '/api',
    catalogService: '/api',
    cartService: '/api',
    orderService: '/api',
  },
};
