############################################
# Azure Cache for Redis
#
# Used by catalog-service (caching) and cart-service (primary store).
# TLS-only, no public network access - reached exclusively via the
# private endpoint in snet-privateendpoints.
#
# NOTE on auth: standard Azure Cache for Redis (Basic/Standard/Premium)
# does not support Azure AD data-plane authentication, so we fall back to
# the access key, stored as a Key Vault secret rather than embedded in
# any app configuration. If ShopFlow later adopts Redis Enterprise, switch
# to `access_keys_authentication_enabled = false` plus Entra ID auth and
# remove the access-key secret entirely.
############################################

resource "azurerm_redis_cache" "this" {
  name                = var.name
  resource_group_name = var.resource_group_name
  location            = var.location

  capacity = var.capacity
  family    = var.family
  sku_name  = var.sku_name

  redis_version = var.redis_version

  non_ssl_port_enabled = false
  minimum_tls_version    = var.minimum_tls_version

  public_network_access_enabled = false

  redis_configuration {
    # Defaults are fine; kept as an explicit block so future tuning
    # (maxmemory-policy, etc.) has an obvious home.
  }

  tags = var.tags
}

############################################
# Private endpoint
############################################

resource "azurerm_private_endpoint" "this" {
  count = var.private_endpoint_subnet_id != null ? 1 : 0

  name                = "pe-${var.name}"
  resource_group_name = var.resource_group_name
  location            = var.location
  subnet_id            = var.private_endpoint_subnet_id

  private_service_connection {
    name                           = "psc-${var.name}"
    private_connection_resource_id = azurerm_redis_cache.this.id
    subresource_names               = ["redisCache"]
    is_manual_connection             = false
  }

  dynamic "private_dns_zone_group" {
    for_each = length(var.private_dns_zone_ids) > 0 ? [1] : []
    content {
      name                 = "default"
      private_dns_zone_ids = var.private_dns_zone_ids
    }
  }

  tags = var.tags
}

############################################
# Store the primary access key in Key Vault
############################################

resource "azurerm_key_vault_secret" "primary_access_key" {
  name         = "${var.name}-primary-access-key"
  value        = azurerm_redis_cache.this.primary_access_key
  key_vault_id = var.key_vault_id

  content_type = "text/plain"

  tags = var.tags
}

############################################
# Diagnostic settings
############################################

resource "azurerm_monitor_diagnostic_setting" "this" {
  count = var.log_analytics_workspace_id != null ? 1 : 0

  name                       = "diag-${var.name}"
  target_resource_id         = azurerm_redis_cache.this.id
  log_analytics_workspace_id = var.log_analytics_workspace_id

  enabled_log {
    category = "ConnectedClientList"
  }

  metric {
    category = "AllMetrics"
  }
}
