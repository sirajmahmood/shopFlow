############################################
# PostgreSQL Flexible Server (VNet-integrated)
#
# Hosts catalogdb, ordersdb and usersdb on a single logical server for the
# dev environment. Split into per-service servers in staging/prod if
# blast-radius isolation is required.
#
# Auth: both Azure AD (Entra ID) auth and password auth are enabled.
# Application services should prefer Azure AD authentication via their
# user-assigned managed identity; the generated password is kept only as
# a break-glass credential in Key Vault.
############################################

resource "random_password" "admin" {
  length      = 32
  special     = true
  min_upper   = 2
  min_lower   = 2
  min_numeric = 2
  # Flexible Server disallows a handful of punctuation characters in the
  # admin password; restrict the special-character set to a safe subset.
  override_special = "!#$%&*()-_=+[]{}<>:?"
}

############################################
# Private DNS zone for VNet-integrated name resolution
############################################

resource "azurerm_private_dns_zone" "postgres" {
  name                = var.private_dns_zone_name
  resource_group_name = var.resource_group_name

  tags = var.tags
}

resource "azurerm_private_dns_zone_virtual_network_link" "postgres" {
  name                  = "link-${var.name}"
  resource_group_name  = var.resource_group_name
  private_dns_zone_name = azurerm_private_dns_zone.postgres.name
  virtual_network_id     = var.vnet_id

  tags = var.tags
}

############################################
# Flexible Server
############################################

resource "azurerm_postgresql_flexible_server" "this" {
  name                = var.name
  resource_group_name = var.resource_group_name
  location            = var.location

  delegated_subnet_id  = var.delegated_subnet_id
  private_dns_zone_id  = azurerm_private_dns_zone.postgres.id

  version   = var.postgres_version
  sku_name  = var.sku_name

  storage_mb   = var.storage_mb
  storage_tier = var.storage_tier

  zone = var.zone

  administrator_login    = var.admin_username
  administrator_password = random_password.admin.result

  authentication {
    active_directory_auth_enabled = true
    password_auth_enabled          = true
  }

  backup_retention_days        = var.backup_retention_days
  geo_redundant_backup_enabled = var.geo_redundant_backup_enabled

  dynamic "high_availability" {
    for_each = var.ha_enabled ? [1] : []
    content {
      mode                      = "ZoneRedundant"
      standby_availability_zone = var.ha_standby_zone
    }
  }

  tags = var.tags

  depends_on = [azurerm_private_dns_zone_virtual_network_link.postgres]

  lifecycle {
    ignore_changes = [
      # Avoid perpetual diffs if Azure nudges the zone during maintenance.
      zone,
    ]
  }
}

############################################
# Databases
############################################

resource "azurerm_postgresql_flexible_server_database" "this" {
  for_each = toset(var.databases)

  name       = each.value
  server_id  = azurerm_postgresql_flexible_server.this.id
  collation  = "en_US.utf8"
  charset     = "UTF8"

  lifecycle {
    prevent_destroy = false
  }
}

############################################
# Azure AD administrator (Entra ID auth)
############################################

resource "azurerm_postgresql_flexible_server_active_directory_administrator" "this" {
  count = var.aad_admin != null ? 1 : 0

  server_name         = azurerm_postgresql_flexible_server.this.name
  resource_group_name = var.resource_group_name
  tenant_id            = data.azurerm_client_config.current.tenant_id

  object_id      = var.aad_admin.object_id
  principal_name = var.aad_admin.principal_name
  principal_type = var.aad_admin.principal_type
}

data "azurerm_client_config" "current" {}

############################################
# Store the generated admin password in Key Vault
############################################

resource "azurerm_key_vault_secret" "admin_password" {
  name         = "${var.name}-admin-password"
  value        = random_password.admin.result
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
  target_resource_id         = azurerm_postgresql_flexible_server.this.id
  log_analytics_workspace_id = var.log_analytics_workspace_id

  enabled_log {
    category = "PostgreSQLLogs"
  }

  enabled_log {
    category = "PostgreSQLFlexSessions"
  }

  enabled_log {
    category = "PostgreSQLFlexQueryStoreRuntime"
  }

  enabled_log {
    category = "PostgreSQLFlexQueryStoreWaitStats"
  }

  enabled_log {
    category = "PostgreSQLFlexTableStats"
  }

  enabled_log {
    category = "PostgreSQLFlexDatabaseXacts"
  }

  metric {
    category = "AllMetrics"
  }
}
