// Template consumed by docker-entrypoint.sh at container startup.
//
// docker-entrypoint.sh runs `envsubst` against this file, substituting the
// API_BASE_URL container environment variable, and writes the result to
// assets/env.js (the file actually loaded by index.html). This lets the
// same built container image be promoted across dev/staging/prod behind
// different Azure API Management / Application Gateway front doors without
// rebuilding the Angular bundle.
//
// Do not load this file directly from index.html.
(function (window) {
  window.__env = window.__env || {};
  window.__env.apiBaseUrl = '${API_BASE_URL}';
})(this);
