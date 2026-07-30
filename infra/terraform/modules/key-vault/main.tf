############################################
# Key Vault
#
# - RBAC authorization (no vault access policies).
# - Purge protection + soft delete for production safety.
# - Private networking only; consumers reach it via the private endpoint
#   in snet-privateendpoints. Callers must grant themselves/identities the
#   appropriate "Key Vault Secrets User" / "Key Vault Administrator" RBAC
#   role separately (kept out of this module so it stays reusable).
############################################

resource "azurerm_key_vault" "this" {
  name                = var.name
  resource_group_name = var.resource_group_name
  location            = var.location
  tenant_id           = var.tenant_id
  sku_name             = var.sku_name

  enable_rbac_authorization    = true
  purge_protection_enabled      = var.purge_protection_enabled
  soft_delete_retention_days    = var.soft_delete_retention_days

  public_network_access_enabled = false

  network_acls {
    default_action = var.network_default_action
    bypass          = "AzureServices"
    ip_rules        = var.allowed_ip_ranges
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
    private_connection_resource_id = azurerm_key_vault.this.id
    subresource_names               = ["vault"]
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
# Diagnostic settings
############################################

resource "azurerm_monitor_diagnostic_setting" "this" {
  count = var.log_analytics_workspace_id != null ? 1 : 0

  name                       = "diag-${var.name}"
  target_resource_id         = azurerm_key_vault.this.id
  log_analytics_workspace_id = var.log_analytics_workspace_id

  enabled_log {
    category = "AuditEvent"
  }

  enabled_log {
    category = "AzurePolicyEvaluationDetails"
  }

  metric {
    category = "AllMetrics"
  }
}
