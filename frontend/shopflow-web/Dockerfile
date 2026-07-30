# syntax=docker/dockerfile:1

########################
# Stage 1: build the Angular app
########################
FROM node:22-alpine AS build
WORKDIR /app

# Install dependencies first (better layer caching)
COPY package*.json ./
RUN npm ci

# Copy source and build the production bundle
COPY . .
RUN npm run build -- --configuration production

########################
# Stage 2: serve with nginx
########################
FROM nginx:alpine AS runtime

# gettext provides envsubst, used by docker-entrypoint.sh to bake the
# runtime API_BASE_URL into assets/env.js at container startup.
RUN apk add --no-cache gettext

# Angular's application builder emits the browser bundle under dist/<project>/browser
COPY --from=build /app/dist/shopflow-web/browser /usr/share/nginx/html

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY docker-entrypoint.sh /docker-entrypoint.sh
RUN chmod +x /docker-entrypoint.sh

EXPOSE 80

ENTRYPOINT ["/docker-entrypoint.sh"]
