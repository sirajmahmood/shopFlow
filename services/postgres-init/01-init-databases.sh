#!/usr/bin/env bash
# Creates one Postgres database per microservice on first container start.
# Add a `create_database <name>` line here if your service needs its own DB
# (mirrors the per-service "usersdb" / "ordersdb" naming convention).
set -e

create_database() {
  local db=$1
  echo "Creating database '${db}' (if it does not already exist)..."
  psql -v ON_ERROR_STOP=1 --username "${POSTGRES_USER}" <<-EOSQL
    SELECT 'CREATE DATABASE ${db}' WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '${db}')\gexec
EOSQL
}

# Owned by user-service
create_database "usersdb"
# Owned by order-service
create_database "ordersdb"
# Owned by catalog-service
create_database "catalogdb"

# cart-service is Redis-only and needs no database.
