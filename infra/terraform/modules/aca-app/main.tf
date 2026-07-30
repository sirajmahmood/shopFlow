############################################
# Reusable Container App module
#
# Instantiated once per ShopFlow service (catalog-service, cart-service,
# order-service, user-service, shopflow-web) via for_each in the root
# module. Each instance gets its own user-assigned managed identity,
# pulls its image from the shared ACR using that identity (no admin
# credentials), and is only reachable internally (ingress is never
# external - public entry happens via App Gateway + APIM).
############################################

resource "azurerm_user_assigned_identity" "this" {
  name                = "id-${var.name}"
  resource_group_name = var.resource_group_name
  location            = var.location

  tags = var.tags
}

resource "azurerm_role_assignment" "acr_pull" {
  scope                = var.acr_id
  role_definition_name = "AcrPull"
  principal_id           = azurerm_user_assigned_identity.this.principal_id
}

resource "azurerm_role_assignment" "key_vault_secrets_user" {
  count = var.key_vault_id != null ? 1 : 0

  scope                = var.key_vault_id
  role_definition_name = "Key Vault Secrets User"
  principal_id           = azurerm_user_assigned_identity.this.principal_id
}

locals {
  # Always expose the app's own client ID as AZURE_CLIENT_ID so
  # DefaultAzureCredential (Spring Cloud Azure, Azure SDKs, etc.) picks the
  # right user-assigned identity automatically instead of guessing - Azure
  # Container Apps does not auto-inject this the way AKS workload identity
  # does. Caller-supplied env_vars are appended after and win on name
  # collisions being irrelevant here since ACA does not de-duplicate; keep
  # AZURE_CLIENT_ID out of your own env_vars list to avoid duplicates.
  effective_env_vars = concat(
    [{ name = "AZURE_CLIENT_ID", value = azurerm_user_assigned_identity.this.client_id, secret_name = null }],
    var.env_vars
  )
}

resource "azurerm_container_app" "this" {
  name                        = var.name
  resource_group_name        = var.resource_group_name
  container_app_environment_id = var.container_app_environment_id
  revision_mode                = var.revision_mode

  identity {
    type          = "UserAssigned"
    identity_ids  = [azurerm_user_assigned_identity.this.id]
  }

  registry {
    server    = var.acr_login_server
    identity  = azurerm_user_assigned_identity.this.id
  }

  dynamic "secret" {
    for_each = var.secrets
    content {
      name                 = secret.value.name
      value                 = secret.value.value
      key_vault_secret_id  = secret.value.key_vault_secret_id
      identity              = secret.value.key_vault_secret_id != null ? azurerm_user_assigned_identity.this.id : null
    }
  }

  template {
    min_replicas = var.min_replicas
    max_replicas = var.max_replicas

    container {
      name    = var.name
      image   = var.image
      cpu     = var.cpu
      memory  = var.memory

      dynamic "env" {
        for_each = local.effective_env_vars
        content {
          name         = env.value.name
          value         = try(env.value.value, null)
          secret_name   = try(env.value.secret_name, null)
        }
      }

      liveness_probe {
        transport                = "HTTP"
        path                      = var.liveness_probe_path
        port                      = var.port
        initial_delay             = var.probe_initial_delay_seconds
        interval_seconds          = 10
        timeout                    = 3
        failure_count_threshold   = 3
      }

      readiness_probe {
        transport                = "HTTP"
        path                      = var.readiness_probe_path
        port                      = var.port
        interval_seconds          = 10
        timeout                    = 3
        failure_count_threshold   = 3
        success_count_threshold   = 1
      }

      startup_probe {
        transport                = "HTTP"
        path                      = var.startup_probe_path
        port                      = var.port
        initial_delay             = var.probe_initial_delay_seconds
        interval_seconds          = 10
        timeout                    = 3
        failure_count_threshold   = 30
      }
    }
  }

  ingress {
    # Internal only - never exposed directly to the internet. The
    # environment itself is also internal_load_balancer_enabled = true.
    external_enabled  = false
    target_port        = var.port
    transport           = "auto"

    traffic_weight {
      latest_revision = true
      percentage        = 100
    }
  }

  tags = var.tags

  depends_on = [azurerm_role_assignment.acr_pull]
}
