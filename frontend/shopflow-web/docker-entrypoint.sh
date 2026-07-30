#!/bin/sh
# ShopFlow frontend container entrypoint.
#
# The Angular bundle is built once and promoted unchanged across dev/staging/
# prod. The real backend base URL (fronted by Azure API Management / App
# Gateway in each environment) is injected at container *startup*, not at
# build time, so the same image works everywhere.
#
# How it works:
#   1. assets/env.template.js (baked into the image) contains a placeholder
#      `${API_BASE_URL}`.
#   2. On startup we run `envsubst` against that template using the
#      API_BASE_URL environment variable provided to the container (e.g. by
#      the Azure Container App revision / Bicep / Terraform config), writing
#      the result to assets/env.js.
#   3. index.html loads assets/env.js *before* the Angular bundle, so
#      `window.__env.apiBaseUrl` is available when ApiConfigService
#      initializes.
set -eu

: "${API_BASE_URL:=/api}"
export API_BASE_URL

TEMPLATE_FILE="/usr/share/nginx/html/assets/env.template.js"
OUTPUT_FILE="/usr/share/nginx/html/assets/env.js"

if [ -f "$TEMPLATE_FILE" ]; then
  envsubst '${API_BASE_URL}' < "$TEMPLATE_FILE" > "$OUTPUT_FILE"
  echo "[docker-entrypoint] Generated $OUTPUT_FILE with API_BASE_URL=${API_BASE_URL}"
else
  echo "[docker-entrypoint] WARNING: $TEMPLATE_FILE not found; skipping runtime env generation." >&2
fi

exec nginx -g 'daemon off;'
