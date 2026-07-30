// Local development default (committed to source control).
//
// When running in a container, this file is overwritten at startup by
// docker-entrypoint.sh, which regenerates it from assets/env.template.js
// using the API_BASE_URL environment variable. During local `ng serve`
// development this generation step never runs, so apiBaseUrl is left empty
// here on purpose: ApiConfigService treats an empty/unset value as "no
// runtime override" and falls back to the per-service localhost URLs
// configured in src/environments/environment.ts.
(function (window) {
  window.__env = window.__env || {};
  window.__env.apiBaseUrl = '';
})(this);
