############################################
# Naming convention & tagging
#
# All resource names are prefixed "shopflow-dev-" (dashes stripped for
# resource types that don't allow them, e.g. Storage Account / ACR / Key
# Vault -> "shopflowdev..."). Globally-unique resource types get a short
# random suffix so multiple engineers/subscriptions can coexist without
# manual name coordination.
############################################

locals {
  project     = "shopflow"
  environment = "dev"

  name_prefix        = "${local.project}-${local.environment}" # shopflow-dev
  name_prefix_nodash = replace(local.name_prefix, "-", "")      # shopflowdev
  suffix              = random_string.suffix.result

  tags = {
    project     = "shopflow"
    environment = "dev"
    managed_by  = "terraform"
  }

  names = {
    resource_group  = "rg-${local.name_prefix}"
    vnet             = "vnet-${local.name_prefix}"
    log_analytics    = "log-${local.name_prefix}"
    app_insights     = "appi-${local.name_prefix}"
    key_vault        = substr("kv-${local.name_prefix_nodash}${local.suffix}", 0, 24)
    acr               = "${local.name_prefix_nodash}acr${local.suffix}"
    storage          = substr("${local.name_prefix_nodash}st${local.suffix}", 0, 24)
    postgres         = "psql-${local.name_prefix}"
    redis             = "redis-${local.name_prefix}"
    aca_environment  = "cae-${local.name_prefix}"
    apim              = "apim-${local.name_prefix}-${local.suffix}"
    app_gateway      = "agw-${local.name_prefix}"
    app_gateway_pip  = "pip-${local.name_prefix}-agw"
  }

  # Common env vars every Spring Boot service gets (Application Insights +
  # Key Vault URI so they can pull anything not passed explicitly).
  common_backend_env_vars = [
    { name = "SPRING_PROFILES_ACTIVE", value = "azure" },
    { name = "AZURE_KEYVAULT_URI", value = module.key_vault.vault_uri },
    { name = "APPLICATIONINSIGHTS_CONNECTION_STRING", secret_name = "app-insights-connection-string" },
  ]
  common_backend_secrets = [
    { name = "app-insights-connection-string", value = module.log_analytics.app_insights_connection_string },
  ]

  # DB credentials: NOTE this uses the server's generated admin credential
  # (from Key Vault) for simplicity. For least-privilege access, provision
  # a dedicated Azure AD role per service (e.g. via a bootstrap script that
  # runs `CREATE ROLE ... IN ROLE azure_ad_user` against each database as
  # the AAD admin) and switch these services to Azure AD token auth
  # instead of the shared admin password. See README.md "Known gaps".
  db_env_vars = [
    { name = "DB_HOST", value = module.postgresql.fqdn },
    { name = "DB_PORT", value = "5432" },
    { name = "DB_USERNAME", value = module.postgresql.admin_username },
    { name = "DB_PASSWORD", secret_name = "db-password" },
  ]
  db_secret = { name = "db-password", key_vault_secret_id = module.postgresql.admin_password_secret_versionless_id }

  redis_env_vars = [
    { name = "REDIS_HOST", value = module.redis.hostname },
    { name = "REDIS_PORT", value = tostring(module.redis.ssl_port) },
    { name = "REDIS_SSL", value = "true" },
    { name = "REDIS_PASSWORD", secret_name = "redis-password" },
  ]
  redis_secret = { name = "redis-password", key_vault_secret_id = module.redis.primary_access_key_secret_versionless_id }

  # Reusable map driving the 5 aca-app module instances (for_each). Image
  # references are built from the ACR login server + a per-service tag so
  # the CI/CD pipeline only needs to vary `var.image_tags`.
  container_apps = {
    catalog-service = {
      image                = "${module.acr.login_server}/catalog-service:${var.image_tags["catalog-service"]}"
      port                  = 8081
      cpu                    = var.service_sizing["catalog-service"].cpu
      memory                 = var.service_sizing["catalog-service"].memory
      min_replicas           = var.service_sizing["catalog-service"].min_replicas
      max_replicas           = var.service_sizing["catalog-service"].max_replicas
      needs_key_vault_access = true
      env_vars = concat(
        local.common_backend_env_vars,
        local.db_env_vars,
        local.redis_env_vars,
        [
          { name = "DB_NAME", value = "catalogdb" },
          { name = "STORAGE_ACCOUNT_NAME", value = module.storage.name },
          { name = "STORAGE_ACCOUNT_BLOB_ENDPOINT", value = module.storage.primary_blob_endpoint },
          { name = "STORAGE_CONTAINER_NAME", value = module.storage.container_name },
        ]
      )
      secrets = concat(local.common_backend_secrets, [local.db_secret, local.redis_secret])
      liveness_probe_path     = "/actuator/health/liveness"
      readiness_probe_path    = "/actuator/health/readiness"
      startup_probe_path      = "/actuator/health"
    }

    cart-service = {
      image                = "${module.acr.login_server}/cart-service:${var.image_tags["cart-service"]}"
      port                  = 8082
      cpu                    = var.service_sizing["cart-service"].cpu
      memory                 = var.service_sizing["cart-service"].memory
      min_replicas           = var.service_sizing["cart-service"].min_replicas
      max_replicas           = var.service_sizing["cart-service"].max_replicas
      needs_key_vault_access = true
      env_vars               = concat(local.common_backend_env_vars, local.redis_env_vars)
      secrets                 = concat(local.common_backend_secrets, [local.redis_secret])
      liveness_probe_path     = "/actuator/health/liveness"
      readiness_probe_path    = "/actuator/health/readiness"
      startup_probe_path      = "/actuator/health"
    }

    order-service = {
      image                = "${module.acr.login_server}/order-service:${var.image_tags["order-service"]}"
      port                  = 8083
      cpu                    = var.service_sizing["order-service"].cpu
      memory                 = var.service_sizing["order-service"].memory
      min_replicas           = var.service_sizing["order-service"].min_replicas
      max_replicas           = var.service_sizing["order-service"].max_replicas
      needs_key_vault_access = true
      env_vars = concat(
        local.common_backend_env_vars,
        local.db_env_vars,
        [{ name = "DB_NAME", value = "ordersdb" }]
      )
      secrets = concat(local.common_backend_secrets, [local.db_secret])
      liveness_probe_path     = "/actuator/health/liveness"
      readiness_probe_path    = "/actuator/health/readiness"
      startup_probe_path      = "/actuator/health"
    }

    user-service = {
      image                = "${module.acr.login_server}/user-service:${var.image_tags["user-service"]}"
      port                  = 8084
      cpu                    = var.service_sizing["user-service"].cpu
      memory                 = var.service_sizing["user-service"].memory
      min_replicas           = var.service_sizing["user-service"].min_replicas
      max_replicas           = var.service_sizing["user-service"].max_replicas
      needs_key_vault_access = true
      env_vars = concat(
        local.common_backend_env_vars,
        local.db_env_vars,
        [
          { name = "DB_NAME", value = "usersdb" },
          { name = "JWT_SIGNING_KEY", secret_name = "jwt-signing-key" },
        ]
      )
      secrets = concat(
        local.common_backend_secrets,
        [local.db_secret, { name = "jwt-signing-key", key_vault_secret_id = azurerm_key_vault_secret.jwt_signing_key.versionless_id }]
      )
      liveness_probe_path     = "/actuator/health/liveness"
      readiness_probe_path    = "/actuator/health/readiness"
      startup_probe_path      = "/actuator/health"
    }

    shopflow-web = {
      image                = "${module.acr.login_server}/shopflow-web:${var.image_tags["shopflow-web"]}"
      port                  = 80
      cpu                    = var.service_sizing["shopflow-web"].cpu
      memory                 = var.service_sizing["shopflow-web"].memory
      min_replicas           = var.service_sizing["shopflow-web"].min_replicas
      max_replicas           = var.service_sizing["shopflow-web"].max_replicas
      needs_key_vault_access = false
      env_vars                = []
      secrets                  = []
      liveness_probe_path     = "/"
      readiness_probe_path    = "/"
      startup_probe_path      = "/"
    }
  }
}
